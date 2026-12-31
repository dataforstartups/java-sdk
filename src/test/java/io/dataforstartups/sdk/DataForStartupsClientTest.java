package io.dataforstartups.sdk;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataForStartupsClientTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String SECRET_TOKEN = "dfs_live_super_secret_token_987654321";

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private DataForStartupsClient.Builder clientBuilder() {
        return DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .token(SECRET_TOKEN)
                .sleeper(d -> {});
    }

    private static void respondJson(HttpExchange exchange, int status, String json) throws IOException {
        respondJson(exchange, status, json, Map.of());
    }

    private static void respondJson(
            HttpExchange exchange,
            int status,
            String json,
            Map<String, String> extraHeaders) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        extraHeaders.forEach((k, v) -> exchange.getResponseHeaders().set(k, v));
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    @Test
    void sendsBearerAuthHeaderAndSupportsEnvFallbackOrder() {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        server.createContext("/v1/datasets", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respondJson(exchange, 200, "{\"datasets\":[]}");
        });

        // Explicit token via apiKey()
        DataForStartupsClient explicit = DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .apiKey(SECRET_TOKEN)
                .envLookup(k -> "from_env")
                .build();
        explicit.listDatasets();
        assertEquals("Bearer " + SECRET_TOKEN, capturedAuth.get());
        assertFalse(explicit.toString().contains(SECRET_TOKEN));

        // DATAFORSTARTUPS_API_KEY wins over DFS_TOKEN and DATAFORSTARTUPS_TOKEN
        DataForStartupsClient env1 = DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .envLookup(k -> switch (k) {
                    case "DATAFORSTARTUPS_API_KEY" -> "tok_api_key";
                    case "DFS_TOKEN" -> "tok_dfs";
                    case "DATAFORSTARTUPS_TOKEN" -> "tok_fallback";
                    default -> null;
                })
                .build();
        env1.listDatasets();
        assertEquals("Bearer tok_api_key", capturedAuth.get());

        // DFS_TOKEN wins when DATAFORSTARTUPS_API_KEY is absent
        DataForStartupsClient env2 = DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .envLookup(k -> switch (k) {
                    case "DFS_TOKEN" -> "tok_dfs";
                    case "DATAFORSTARTUPS_TOKEN" -> "tok_fallback";
                    default -> null;
                })
                .build();
        env2.listDatasets();
        assertEquals("Bearer tok_dfs", capturedAuth.get());

        // DATAFORSTARTUPS_TOKEN used when first two are absent
        DataForStartupsClient env3 = DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .envLookup(k -> "DATAFORSTARTUPS_TOKEN".equals(k) ? "tok_fallback" : null)
                .build();
        env3.listDatasets();
        assertEquals("Bearer tok_fallback", capturedAuth.get());
    }

    @Test
    void listDatasetsUnwrapsDatasetsEnvelope() {
        server.createContext("/v1/datasets", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());
            respondJson(exchange, 200, """
                    {
                      "datasets": [
                        {
                          "id": "startup-directories",
                          "title": "Startup Directories",
                          "description": "Curated startup directories",
                          "schema_family": "directory",
                          "fields": ["id", "name", "url"],
                          "updated_at": "2026-12-21"
                        },
                        {
                          "id": "x-launches",
                          "title": "X Launches",
                          "description": "Verified X launch posts",
                          "schema_family": "x_launch",
                          "fields": ["id", "likes", "views"],
                          "updated_at": "2026-12-22"
                        },
                        {
                          "id": "oss-perks",
                          "title": "OSS Perks",
                          "description": "Open-source perks",
                          "schema_family": "perk",
                          "fields": ["id", "provider", "value_usd"],
                          "updated_at": "2026-12-23"
                        }
                      ]
                    }
                    """);
        });

        List<DatasetSummary> datasets = clientBuilder().build().listDatasets();
        assertEquals(3, datasets.size());
        assertEquals("startup-directories", datasets.get(0).getId());
        assertEquals("directory", datasets.get(0).getSchemaFamily());
        assertEquals(List.of("id", "name", "url"), datasets.get(0).getFields());
        assertEquals("x_launch", datasets.get(1).getSchemaFamily());
        assertEquals("perk", datasets.get(2).getSchemaFamily());
    }

    @Test
    void describeDatasetReturnsFieldsAndEnumValues() {
        server.createContext("/v1/datasets/mac-app-directories", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());
            respondJson(exchange, 200, """
                    {
                      "dataset": "mac-app-directories",
                      "title": "Mac App Directories",
                      "description": "Directories for Mac apps",
                      "schema_family": "directory",
                      "updated_at": "2026-12-21",
                      "fields": [
                        {
                          "name": "cost",
                          "type": "enum",
                          "values": ["free", "paid", "freemium"],
                          "description": "Submission pricing tier"
                        }
                      ]
                    }
                    """);
        });

        DatasetDescription desc = clientBuilder().build().describeDataset("mac-app-directories");
        assertEquals("mac-app-directories", desc.getDataset());
        assertEquals("directory", desc.getSchemaFamily());
        assertEquals(1, desc.getFields().size());
        FieldDescriptor cost = desc.getFields().get(0);
        assertEquals("cost", cost.getName());
        assertEquals("enum", cost.getType());
        assertEquals(List.of("free", "paid", "freemium"), cost.getValues());
    }

    @Test
    void queryDatasetAndQueryDirectoriesSendPayloadAndHandleEmptyPage() {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/v1/datasets/startup-directories/query", exchange -> {
            assertEquals("POST", exchange.getRequestMethod());
            receivedBody.set(readBody(exchange));
            respondJson(exchange, 200, """
                    {
                      "rows": [],
                      "next_cursor": null
                    }
                    """);
        });

        QueryRequest req = QueryRequest.builder()
                .filter("cost", "free")
                .filter("requires_backlink", false)
                .sort("last_verified")
                .limit(10)
                .build();

        QueryResponse resp = clientBuilder().build().queryDirectories("startup-directories", req);
        assertTrue(resp.getRows().isEmpty());
        assertNull(resp.getNextCursor());
        assertFalse(resp.hasNextCursor());

        assertNotNull(receivedBody.get());
        assertTrue(receivedBody.get().contains("\"cost\":\"free\""));
        assertTrue(receivedBody.get().contains("\"sort\":\"last_verified\""));
        assertTrue(receivedBody.get().contains("\"limit\":10"));
    }

    @Test
    void queryAllContinuesThroughEmptyPageWithNextCursorAndStopsOnRepeatedCursor() {
        List<String> seenCursors = new ArrayList<>();
        server.createContext("/v1/datasets/startup-directories/query", exchange -> {
            Map<String, Object> body = MAPPER.readValue(readBody(exchange), new TypeReference<>() {});
            String cursor = (String) body.get("cursor");
            seenCursors.add(cursor);

            if (cursor == null) {
                // Page 1: non-empty rows + next_cursor
                respondJson(exchange, 200, """
                        {
                          "rows": [{"id": "row-1"}],
                          "next_cursor": "cur-2"
                        }
                        """);
            } else if ("cur-2".equals(cursor)) {
                // Page 2: EMPTY rows, but non-empty next_cursor -> MUST continue paging!
                respondJson(exchange, 200, """
                        {
                          "rows": [],
                          "next_cursor": "cur-3"
                        }
                        """);
            } else if ("cur-3".equals(cursor)) {
                // Page 3: rows + repeated cursor ("cur-3") -> MUST stop to avoid infinite loop
                respondJson(exchange, 200, """
                        {
                          "rows": [{"id": "row-2"}, {"id": "row-3"}],
                          "next_cursor": "cur-3"
                        }
                        """);
            } else {
                respondJson(exchange, 500, "{\"error\":\"unexpected\",\"message\":\"Unexpected cursor\"}");
            }
        });

        List<Map<String, Object>> rows = clientBuilder().build()
                .queryAll("startup-directories", QueryRequest.builder().limit(2).build());

        assertEquals(3, rows.size());
        assertEquals("row-1", rows.get(0).get("id"));
        assertEquals("row-2", rows.get(1).get("id"));
        assertEquals("row-3", rows.get(2).get("id"));
        assertEquals(java.util.Arrays.asList(null, "cur-2", "cur-3"), seenCursors);
    }

    @Test
    void authenticationErrorsNeverLeakTokenOrAuthorizationHeader() {
        server.createContext("/v1/datasets", exchange ->
                respondJson(exchange, 401,
                        "{\"error\":\"unauthorized\",\"message\":\"Invalid Bearer token: " + SECRET_TOKEN + "\"}"));
        server.createContext("/v1/datasets/startup-directories/export", exchange ->
                respondJson(exchange, 403,
                        "{\"error\":\"insufficient_scope\",\"message\":\"Token " + SECRET_TOKEN + " lacks datasets:export\"}"));

        DataForStartupsClient client = clientBuilder().build();

        AuthenticationException ex401 = assertThrows(AuthenticationException.class, client::listDatasets);
        assertEquals(401, ex401.getStatusCode());
        assertEquals("unauthorized", ex401.getErrorCode());
        assertFalse(ex401.getMessage().contains(SECRET_TOKEN));
        assertFalse(ex401.getMessage().contains("Authorization"));
        assertFalse(ex401.getApiMessage().contains(SECRET_TOKEN));
        assertFalse(ex401.toString().contains(SECRET_TOKEN));

        AuthenticationException ex403 = assertThrows(
                AuthenticationException.class,
                () -> client.exportDataset("startup-directories", ExportRequest.csv()));
        assertEquals(403, ex403.getStatusCode());
        assertEquals("insufficient_scope", ex403.getErrorCode());
        assertFalse(ex403.getMessage().contains(SECRET_TOKEN));
        assertFalse(ex403.getApiMessage().contains(SECRET_TOKEN));
        assertFalse(ex403.toString().contains(SECRET_TOKEN));
    }

    @Test
    void maps402PaymentRequiredWithCheckoutUrlAnd400And404() {
        server.createContext("/v1/datasets/startup-directories/query", exchange ->
                respondJson(exchange, 402, """
                        {
                          "error": "payment_required",
                          "message": "Free plan 25-row limit reached.",
                          "checkout_url": "https://checkout.dodopayments.com/session/abc123"
                        }
                        """));
        server.createContext("/v1/datasets/bad-filter/query", exchange ->
                respondJson(exchange, 400, """
                        {
                          "error": "invalid_filter",
                          "message": "Unknown filter field: bogus"
                        }
                        """));
        server.createContext("/v1/datasets/missing-ds", exchange ->
                respondJson(exchange, 404, """
                        {
                          "error": "not_found",
                          "message": "Dataset not found"
                        }
                        """));

        DataForStartupsClient client = clientBuilder().build();

        PaymentRequiredException ex402 = assertThrows(
                PaymentRequiredException.class,
                () -> client.queryDataset("startup-directories", QueryRequest.empty()));
        assertEquals(402, ex402.getStatusCode());
        assertEquals("payment_required", ex402.getErrorCode());
        assertEquals("https://checkout.dodopayments.com/session/abc123", ex402.getCheckoutUrl());

        InvalidRequestException ex400 = assertThrows(
                InvalidRequestException.class,
                () -> client.queryDataset("bad-filter", QueryRequest.empty()));
        assertEquals(400, ex400.getStatusCode());
        assertEquals("invalid_filter", ex400.getErrorCode());

        NotFoundException ex404 = assertThrows(
                NotFoundException.class,
                () -> client.describeDataset("missing-ds"));
        assertEquals(404, ex404.getStatusCode());
        assertEquals("not_found", ex404.getErrorCode());
    }

    @Test
    void keepsDatasetsFamiliesAccessAndErrorCodesItDoesNotKnow() {
        server.createContext("/v1/datasets", exchange -> respondJson(exchange, 200, """
                {
                  "datasets": [
                    {
                      "id": "moon-landings",
                      "title": "Moon Landings",
                      "description": "Not a real dataset",
                      "schema_family": "lunar",
                      "access": "invite_only",
                      "fields": ["id"],
                      "updated_at": "2026-12-31"
                    }
                  ]
                }
                """));
        server.createContext("/v1/datasets/moon-landings", exchange -> respondJson(exchange, 200, """
                {
                  "dataset": "moon-landings",
                  "title": "Moon Landings",
                  "description": "Not a real dataset",
                  "schema_family": "lunar",
                  "access": "invite_only",
                  "updated_at": "2026-12-31",
                  "fields": [{"name": "crater", "type": "geo_shape", "description": "Where"}]
                }
                """));
        server.createContext("/v1/datasets/moon-landings/query", exchange -> respondJson(exchange, 200, """
                {"rows": [{"id": "m1"}], "next_cursor": null, "preview_limited": true}
                """));
        server.createContext("/v1/datasets/moon-landings/export", exchange ->
                respondJson(exchange, 409, "{\"error\":\"moon_closed\",\"message\":\"Come back later.\"}"));

        DataForStartupsClient client = clientBuilder().build();

        DatasetSummary summary = client.listDatasets().get(0);
        assertEquals("moon-landings", summary.getId());
        assertEquals("lunar", summary.getSchemaFamily());
        assertEquals("invite_only", summary.getAccess());

        DatasetDescription description = client.describeDataset(summary.getId());
        assertEquals("lunar", description.getSchemaFamily());
        assertEquals("invite_only", description.getAccess());
        assertEquals("geo_shape", description.getFields().get(0).getType());

        QueryResponse page = client.queryDataset(summary.getId());
        assertEquals("m1", page.getRows().get(0).get("id"));
        assertTrue(page.isPreviewLimited());

        DataForStartupsException ex = assertThrows(
                DataForStartupsException.class,
                () -> client.exportDataset(summary.getId(), ExportRequest.csv()));
        assertEquals("moon_closed", ex.getErrorCode());
        assertEquals("Come back later.", ex.getApiMessage());
    }

    @Test
    void queryAllKeepsRowsAndCursorWhenTheMonthRunsOut() {
        server.createContext("/v1/datasets/angel-investors/query", exchange -> {
            if (readBody(exchange).contains("cur-2")) {
                respondJson(exchange, 402, """
                        {
                          "error": "row_limit_reached",
                          "message": "You used the 10,000 rows of this month.",
                          "resets_at": "2027-01-01T00:00:00.000Z"
                        }
                        """);
            } else {
                respondJson(exchange, 200, "{\"rows\":[{\"id\":\"a1\"},{\"id\":\"a2\"}],\"next_cursor\":\"cur-2\"}");
            }
        });

        DataForStartupsClient client = clientBuilder().build();

        PaymentRequiredException ex = assertThrows(
                PaymentRequiredException.class,
                () -> client.queryAll("angel-investors"));
        assertEquals("row_limit_reached", ex.getErrorCode());
        assertEquals("You used the 10,000 rows of this month.", ex.getApiMessage());
        assertEquals("2027-01-01T00:00:00.000Z", ex.getResetsAt());
        assertNull(ex.getCheckoutUrl());
        assertEquals(List.of(Map.of("id", "a1"), Map.of("id", "a2")), ex.getPartialRows());
        assertEquals("cur-2", ex.getResumeCursor());
    }

    @Test
    void retriesSafeReadsHonoringRetryAfterDeltaSecondsAndHttpDate() {
        Instant fixedNow = Instant.parse("2026-12-23T10:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        String httpDatePlus3s = DateTimeFormatter.RFC_1123_DATE_TIME
                .format(ZonedDateTime.ofInstant(fixedNow.plusSeconds(3), ZoneOffset.UTC));

        AtomicInteger attempts = new AtomicInteger();
        server.createContext("/v1/datasets/startup-directories/query", exchange -> {
            int n = attempts.incrementAndGet();
            if (n == 1) {
                respondJson(
                        exchange,
                        429,
                        "{\"error\":\"rate_limited\",\"message\":\"Slow down\"}",
                        Map.of("Retry-After", "2"));
            } else if (n == 2) {
                respondJson(
                        exchange,
                        503,
                        "{\"error\":\"unavailable\",\"message\":\"Try again\"}",
                        Map.of("Retry-After", httpDatePlus3s));
            } else {
                respondJson(exchange, 200, "{\"rows\":[{\"id\":\"ok\"}],\"next_cursor\":null}");
            }
        });

        List<Duration> sleeps = new ArrayList<>();
        DataForStartupsClient client = clientBuilder()
                .maxRetries(2)
                .maxRetryDelay(Duration.ofSeconds(10))
                .clock(fixedClock)
                .sleeper(sleeps::add)
                .build();

        QueryResponse resp = client.queryDataset("startup-directories", QueryRequest.empty());
        assertEquals(1, resp.getRows().size());
        assertEquals(3, attempts.get());
        assertEquals(List.of(Duration.ofSeconds(2), Duration.ofSeconds(3)), sleeps);
    }

    @Test
    void failsFastWithoutSleepingWhenRetryAfterExceedsMaxRetryDelay() {
        AtomicInteger attempts = new AtomicInteger();
        server.createContext("/v1/datasets", exchange -> {
            attempts.incrementAndGet();
            respondJson(
                    exchange,
                    429,
                    "{\"error\":\"rate_limited\",\"message\":\"Too many requests\"}",
                    Map.of("Retry-After", "30"));
        });

        List<Duration> sleeps = new ArrayList<>();
        DataForStartupsClient client = clientBuilder()
                .maxRetries(2)
                .maxRetryDelay(Duration.ofSeconds(10))
                .sleeper(sleeps::add)
                .build();

        RateLimitException ex = assertThrows(RateLimitException.class, client::listDatasets);
        assertEquals(429, ex.getStatusCode());
        assertEquals(30L, ex.getRetryAfterSeconds());
        assertEquals(Duration.ofSeconds(30), ex.getRetryAfter());
        assertEquals(1, attempts.get(), "Must fail fast without retrying when Retry-After > maxRetryDelay");
        assertTrue(sleeps.isEmpty(), "Must not sleep when failing fast");
    }

    @Test
    void exportDatasetNeverRetriesAutomaticallyEvenOn429Or503() {
        AtomicInteger attempts429 = new AtomicInteger();
        server.createContext("/v1/datasets/startup-directories/export", exchange -> {
            attempts429.incrementAndGet();
            respondJson(
                    exchange,
                    429,
                    "{\"error\":\"rate_limited\",\"message\":\"Rate limited\"}",
                    Map.of("Retry-After", "1"));
        });

        AtomicInteger attempts503 = new AtomicInteger();
        server.createContext("/v1/datasets/oss-perks/export", exchange -> {
            attempts503.incrementAndGet();
            respondJson(exchange, 503, "{\"error\":\"unavailable\",\"message\":\"Service unavailable\"}");
        });

        List<Duration> sleeps = new ArrayList<>();
        DataForStartupsClient client = clientBuilder()
                .maxRetries(3)
                .sleeper(sleeps::add)
                .build();

        RateLimitException ex429 = assertThrows(
                RateLimitException.class,
                () -> client.exportDataset("startup-directories", ExportRequest.csv()));
        assertEquals(429, ex429.getStatusCode());
        assertEquals(1L, ex429.getRetryAfterSeconds());
        assertEquals(1, attempts429.get(), "exportDataset must never retry on 429");

        DataForStartupsException ex503 = assertThrows(
                DataForStartupsException.class,
                () -> client.exportDataset("oss-perks", ExportRequest.json()));
        assertEquals(503, ex503.getStatusCode());
        assertEquals(1, attempts503.get(), "exportDataset must never retry on 503");

        assertTrue(sleeps.isEmpty(), "exportDataset must never sleep/retry");
    }

    @Test
    void exportDatasetDownloadExportAndGetAuthProviders() {
        server.createContext("/v1/datasets/startup-credits/export", exchange -> {
            assertEquals("POST", exchange.getRequestMethod());
            String body = readBody(exchange);
            assertTrue(body.contains("\"format\":\"csv\""));
            assertTrue(body.contains("\"provider\":\"AWS\""));
            respondJson(exchange, 200, """
                    {
                      "url": "https://api.dataforstartups.io/v1/exports/exp-123",
                      "expires_at": "2026-12-23T12:00:00.000Z"
                    }
                    """);
        });

        server.createContext("/v1/exports/exp-123", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());
            byte[] csv = "id,provider\n1,AWS\n".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/csv");
            exchange.sendResponseHeaders(200, csv.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(csv);
            }
        });

        server.createContext("/v1/auth/providers", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());
            respondJson(exchange, 200, """
                    {
                      "email_otp": true,
                      "google": true,
                      "github": false
                    }
                    """);
        });

        DataForStartupsClient client = clientBuilder().build();

        ExportResponse export = client.exportDataset(
                "startup-credits",
                ExportRequest.builder().format("csv").filter("provider", "AWS").build());
        assertEquals("https://api.dataforstartups.io/v1/exports/exp-123", export.getUrl());
        assertEquals("2026-12-23T12:00:00.000Z", export.getExpiresAt());

        String csv = client.downloadExport("exp-123");
        assertEquals("id,provider\n1,AWS\n", csv);

        AuthProvidersResponse providers = client.getAuthProviders();
        assertTrue(providers.isEmailOtp());
        assertTrue(providers.isGoogle());
        assertFalse(providers.isGithub());
    }

    @Test
    void retriesOn502And504WithExponentialBackoffAndThrowsWhenExhausted() {
        AtomicInteger attempts = new AtomicInteger();
        server.createContext("/v1/datasets", exchange -> {
            int n = attempts.incrementAndGet();
            int status = (n == 1) ? 502 : 504;
            respondJson(exchange, status, "{\"error\":\"gateway_error\",\"message\":\"Upstream timeout\"}");
        });

        List<Duration> sleeps = new ArrayList<>();
        DataForStartupsClient client = clientBuilder()
                .maxRetries(2)
                .maxRetryDelay(Duration.ofSeconds(10))
                .sleeper(sleeps::add)
                .build();

        DataForStartupsException ex = assertThrows(DataForStartupsException.class, client::listDatasets);
        assertEquals(504, ex.getStatusCode());
        assertEquals(3, attempts.get());
        assertEquals(List.of(Duration.ofMillis(250), Duration.ofMillis(500)), sleeps);
    }

    @Test
    void unauthenticatedClientOmitsAuthorizationHeader() {
        AtomicReference<String> capturedAuth = new AtomicReference<>("UNSET");
        server.createContext("/v1/auth/providers", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respondJson(exchange, 200, "{\"email_otp\":true,\"google\":false,\"github\":true}");
        });

        DataForStartupsClient client = DataForStartupsClient.builder()
                .baseUrl(baseUrl)
                .envLookup(k -> null)
                .build();

        AuthProvidersResponse providers = client.getAuthProviders();
        assertTrue(providers.isEmailOtp());
        assertNull(capturedAuth.get());
    }
}
