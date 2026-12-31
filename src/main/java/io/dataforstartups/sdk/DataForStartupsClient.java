package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Official Java client for the DataForStartups Public REST API.
 */
public final class DataForStartupsClient {
    public static final String DEFAULT_BASE_URL = "https://api.dataforstartups.io";
    public static final int DEFAULT_MAX_RETRIES = 2;
    public static final Duration DEFAULT_MAX_RETRY_DELAY = Duration.ofSeconds(10);
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);
    public static final String SDK_USER_AGENT = "dataforstartups-java/0.2.0";

    private static final long BASE_BACKOFF_MILLIS = 250L;
    private static final String[] TOKEN_ENV_VARS = {
            "DATAFORSTARTUPS_API_KEY",
            "DFS_TOKEN",
            "DATAFORSTARTUPS_TOKEN"
    };

    private final String baseUrl;
    private final String token;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final int maxRetries;
    private final Duration maxRetryDelay;
    private final Duration timeout;
    private final Sleeper sleeper;
    private final Clock clock;
    private final String userAgent;

    private DataForStartupsClient(Builder builder) {
        this.baseUrl = normalizeBaseUrl(builder.baseUrl != null ? builder.baseUrl : DEFAULT_BASE_URL);
        this.token = resolveToken(builder.token, builder.envLookup);
        this.httpClient = builder.httpClient != null
                ? builder.httpClient
                : HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.objectMapper = new ObjectMapper();
        this.maxRetries = builder.maxRetries;
        this.maxRetryDelay = builder.maxRetryDelay;
        this.timeout = builder.timeout;
        this.sleeper = builder.sleeper;
        this.clock = builder.clock;
        this.userAgent = builder.userAgent != null ? builder.userAgent : SDK_USER_AGENT;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static DataForStartupsClient fromEnv() {
        return builder().build();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public Duration getMaxRetryDelay() {
        return maxRetryDelay;
    }

    public List<DatasetSummary> listDatasets() {
        HttpResponse<String> response = sendJson("GET", "/v1/datasets", null, true);
        DatasetsEnvelope envelope = readJson(response.body(), DatasetsEnvelope.class);
        return envelope.datasets == null ? Collections.emptyList() : Collections.unmodifiableList(envelope.datasets);
    }

    public DatasetDescription describeDataset(String dataset) {
        String encoded = encodePathSegment(dataset, "dataset");
        HttpResponse<String> response = sendJson("GET", "/v1/datasets/" + encoded, null, true);
        return readJson(response.body(), DatasetDescription.class);
    }

    public QueryResponse queryDataset(String dataset) {
        return queryDataset(dataset, QueryRequest.empty());
    }

    public QueryResponse queryDataset(String dataset, QueryRequest request) {
        String encoded = encodePathSegment(dataset, "dataset");
        QueryRequest payload = request != null ? request : QueryRequest.empty();
        HttpResponse<String> response = sendJson("POST", "/v1/datasets/" + encoded + "/query", payload, true);
        return readJson(response.body(), QueryResponse.class);
    }

    public QueryResponse queryDirectories(String dataset) {
        return queryDirectories(dataset, QueryRequest.empty());
    }

    public QueryResponse queryDirectories(String dataset, QueryRequest request) {
        return queryDataset(dataset, request);
    }

    /**
     * Same as {@link #queryAll(String, QueryRequest)}, without filters. Every row counts towards your month.
     */
    public List<Map<String, Object>> queryAll(String dataset) {
        return queryAll(dataset, QueryRequest.empty());
    }

    /**
     * Fetches every page and returns the rows in one list.
     *
     * <p>When a later page fails, the exception still has the rows of the pages before it in
     * {@link DataForStartupsException#getPartialRows()}. To go on without paying for them again, send
     * {@link DataForStartupsException#getResumeCursor()} as the cursor.
     */
    public List<Map<String, Object>> queryAll(String dataset, QueryRequest request) {
        List<Map<String, Object>> allRows = new ArrayList<>();
        CursorRowIterator iterator = rowIterator(dataset, request);
        try {
            while (iterator.hasNext()) {
                allRows.add(iterator.next());
            }
        } catch (DataForStartupsException e) {
            e.keepPartialRows(allRows, iterator.nextRequest.getCursor());
            throw e;
        }
        return Collections.unmodifiableList(allRows);
    }

    /**
     * Fetches pages one by one while you iterate, so you already have the earlier rows when a later page fails.
     */
    public Iterator<Map<String, Object>> iterateQuery(String dataset, QueryRequest request) {
        return rowIterator(dataset, request);
    }

    private CursorRowIterator rowIterator(String dataset, QueryRequest request) {
        encodePathSegment(dataset, "dataset");
        return new CursorRowIterator(dataset, request != null ? request : QueryRequest.empty());
    }

    public ExportResponse exportDataset(String dataset, ExportRequest request) {
        String encoded = encodePathSegment(dataset, "dataset");
        Objects.requireNonNull(request, "request must not be null");
        // Exports are non-idempotent and MUST NEVER be retried automatically.
        HttpResponse<String> response = sendJson("POST", "/v1/datasets/" + encoded + "/export", request, false);
        return readJson(response.body(), ExportResponse.class);
    }

    /**
     * Downloads the file of an export. Its link works for 15 minutes and 3 downloads.
     */
    public String downloadExport(String exportId) {
        String encoded = encodePathSegment(exportId, "exportId");
        HttpResponse<String> response = sendRequest("GET", "/v1/exports/" + encoded, null, "*/*", true);
        return response.body();
    }

    public AuthProvidersResponse getAuthProviders() {
        HttpResponse<String> response = sendJson("GET", "/v1/auth/providers", null, true);
        return readJson(response.body(), AuthProvidersResponse.class);
    }

    private HttpResponse<String> sendJson(String method, String path, Object body, boolean retryable) {
        String jsonBody = null;
        if (body != null) {
            try {
                jsonBody = objectMapper.writeValueAsString(body);
            } catch (IOException e) {
                throw new DataForStartupsException("Failed to serialize request payload", e);
            }
        }
        return sendRequest(method, path, jsonBody, "application/json", retryable);
    }

    private HttpResponse<String> sendRequest(
            String method,
            String path,
            String jsonBody,
            String acceptHeader,
            boolean retryable) {
        int allowedRetries = retryable ? maxRetries : 0;

        for (int attempt = 0; ; attempt++) {
            HttpRequest request = buildHttpRequest(method, path, jsonBody, acceptHeader);
            HttpResponse<String> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new DataForStartupsException("HTTP request interrupted", e);
            } catch (IOException e) {
                String safeMsg = sanitize(e.getMessage());
                throw new DataForStartupsException(
                        safeMsg != null ? "HTTP request failed: " + safeMsg : "HTTP request failed");
            }

            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return response;
            }

            RetryAfter retryAfter = parseRetryAfter(response.headers());
            boolean statusRetryable = isRetryableStatus(status);

            if (retryable && statusRetryable) {
                if (retryAfter != null && retryAfter.delay.compareTo(maxRetryDelay) > 0) {
                    // Fail fast when Retry-After exceeds maxRetryDelay instead of sleeping for a capped duration.
                    throw buildException(status, response.body(), retryAfter);
                }
                if (attempt < allowedRetries) {
                    Duration delay = retryAfter != null
                            ? retryAfter.delay
                            : computeBackoff(attempt);
                    sleepBeforeRetry(delay);
                    continue;
                }
            }

            throw buildException(status, response.body(), retryAfter);
        }
    }

    private HttpRequest buildHttpRequest(String method, String path, String jsonBody, String acceptHeader) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Accept", acceptHeader)
                .header("User-Agent", userAgent);

        if (token != null && !token.isEmpty()) {
            builder.header("Authorization", "Bearer " + token);
        }

        if ("POST".equals(method)) {
            builder.header("Content-Type", "application/json");
            builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody != null ? jsonBody : "{}", StandardCharsets.UTF_8));
        } else {
            builder.GET();
        }

        return builder.build();
    }

    private Duration computeBackoff(int attempt) {
        long shift = Math.min(attempt, 10);
        Duration backoff = Duration.ofMillis(BASE_BACKOFF_MILLIS << shift);
        return backoff.compareTo(maxRetryDelay) > 0 ? maxRetryDelay : backoff;
    }

    private void sleepBeforeRetry(Duration delay) {
        if (delay == null || delay.isZero() || delay.isNegative()) {
            return;
        }
        try {
            sleeper.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DataForStartupsException("Retry wait interrupted", e);
        }
    }

    private static boolean isRetryableStatus(int status) {
        return status == 429 || status == 502 || status == 503 || status == 504;
    }

    private RetryAfter parseRetryAfter(HttpHeaders headers) {
        Optional<String> header = headers.firstValue("Retry-After");
        if (header.isEmpty()) {
            return null;
        }
        String raw = header.get().trim();
        if (raw.isEmpty()) {
            return null;
        }

        // Delta-seconds (integer or decimal)
        try {
            long seconds = Long.parseLong(raw);
            long clamped = Math.max(0L, seconds);
            return new RetryAfter(Duration.ofSeconds(clamped), clamped);
        } catch (NumberFormatException ignored) {
            // Try decimal delta-seconds or HTTP-date
        }

        try {
            double seconds = Double.parseDouble(raw);
            if (!Double.isNaN(seconds) && !Double.isInfinite(seconds)) {
                double clamped = Math.max(0.0, seconds);
                long millis = (long) Math.ceil(clamped * 1000.0);
                long roundedSeconds = (long) Math.ceil(clamped);
                return new RetryAfter(Duration.ofMillis(millis), roundedSeconds);
            }
        } catch (NumberFormatException ignored) {
            // Try HTTP-date
        }

        try {
            ZonedDateTime target = ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME);
            Instant now = clock.instant();
            Duration delta = Duration.between(now, target.toInstant());
            if (delta.isNegative()) {
                delta = Duration.ZERO;
            }
            long roundedSeconds = (delta.toMillis() + 999L) / 1000L;
            return new RetryAfter(delta, roundedSeconds);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private DataForStartupsException buildException(int status, String body, RetryAfter retryAfter) {
        ErrorPayload payload = parseErrorPayload(body);
        String errorCode = payload != null ? sanitize(payload.error) : null;
        String apiMessage = payload != null ? sanitize(payload.message) : null;
        String checkoutUrl = payload != null ? sanitize(payload.checkoutUrl) : null;
        String resetsAt = payload != null ? sanitize(payload.resetsAt) : null;

        if (apiMessage == null || apiMessage.isBlank()) {
            apiMessage = defaultMessageForStatus(status);
        }

        return switch (status) {
            case 400 -> new InvalidRequestException(status, errorCode, apiMessage);
            case 401, 403 -> new AuthenticationException(status, errorCode, apiMessage);
            case 402 -> new PaymentRequiredException(status, errorCode, apiMessage, checkoutUrl, resetsAt);
            case 404 -> new NotFoundException(status, errorCode, apiMessage);
            case 429 -> new RateLimitException(
                    status,
                    errorCode != null ? errorCode : "rate_limited",
                    apiMessage,
                    retryAfter != null ? retryAfter.seconds : null);
            default -> new DataForStartupsException(status, errorCode, apiMessage);
        };
    }

    private static String defaultMessageForStatus(int status) {
        return switch (status) {
            case 400 -> "Invalid request";
            case 401 -> "Unauthorized";
            case 402 -> "Payment required";
            case 403 -> "Forbidden";
            case 404 -> "Not found";
            case 429 -> "Rate limit exceeded";
            default -> "Unexpected API error";
        };
    }

    private ErrorPayload parseErrorPayload(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(body, ErrorPayload.class);
        } catch (IOException ignored) {
            return null;
        }
    }

    private <T> T readJson(String body, Class<T> type) {
        try {
            return objectMapper.readValue(body, type);
        } catch (IOException e) {
            throw new DataForStartupsException("Failed to deserialize API response", e);
        }
    }

    private String sanitize(String text) {
        if (text == null || token == null || token.isEmpty()) {
            return text;
        }
        return text.replace(token, "[REDACTED]");
    }

    private static String normalizeBaseUrl(String raw) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        int end = trimmed.length();
        while (end > 0 && trimmed.charAt(end - 1) == '/') {
            end--;
        }
        return trimmed.substring(0, end);
    }

    private static String resolveToken(String explicitToken, Function<String, String> envLookup) {
        if (explicitToken != null && !explicitToken.isBlank()) {
            return explicitToken.trim();
        }
        Function<String, String> lookup = envLookup != null ? envLookup : System::getenv;
        for (String envVar : TOKEN_ENV_VARS) {
            String value = lookup.apply(envVar);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static String encodePathSegment(String value, String paramName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(paramName + " must not be null or blank");
        }
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    @Override
    public String toString() {
        return "DataForStartupsClient{"
                + "baseUrl='" + baseUrl + '\''
                + ", authenticated=" + (token != null && !token.isEmpty())
                + ", maxRetries=" + maxRetries
                + ", maxRetryDelay=" + maxRetryDelay
                + '}';
    }

    private final class CursorRowIterator implements Iterator<Map<String, Object>> {
        private final String dataset;
        private QueryRequest nextRequest;
        private String previousCursor;
        private boolean hasMorePages = true;
        private Iterator<Map<String, Object>> currentPageIterator = Collections.emptyIterator();

        private CursorRowIterator(String dataset, QueryRequest initialRequest) {
            this.dataset = dataset;
            this.nextRequest = initialRequest;
            this.previousCursor = initialRequest.getCursor();
        }

        @Override
        public boolean hasNext() {
            while (!currentPageIterator.hasNext() && hasMorePages) {
                QueryResponse page = queryDataset(dataset, nextRequest);
                List<Map<String, Object>> rows = page.getRows();
                currentPageIterator = rows != null ? rows.iterator() : Collections.emptyIterator();

                String nextCursor = page.getNextCursor();
                if (nextCursor != null && !nextCursor.isEmpty() && !nextCursor.equals(previousCursor)) {
                    previousCursor = nextCursor;
                    nextRequest = nextRequest.withCursor(nextCursor);
                    hasMorePages = true;
                } else {
                    hasMorePages = false;
                }
            }
            return currentPageIterator.hasNext();
        }

        @Override
        public Map<String, Object> next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            return currentPageIterator.next();
        }
    }

    private record RetryAfter(Duration delay, long seconds) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static final class DatasetsEnvelope {
        final List<DatasetSummary> datasets;

        @JsonCreator
        DatasetsEnvelope(@JsonProperty("datasets") List<DatasetSummary> datasets) {
            this.datasets = datasets;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static final class ErrorPayload {
        final String error;
        final String message;
        final String checkoutUrl;
        final String resetsAt;

        @JsonCreator
        ErrorPayload(
                @JsonProperty("error") String error,
                @JsonProperty("message") String message,
                @JsonProperty("checkout_url") String checkoutUrl,
                @JsonProperty("resets_at") String resetsAt) {
            this.error = error;
            this.message = message;
            this.checkoutUrl = checkoutUrl;
            this.resetsAt = resetsAt;
        }
    }

    public static final class Builder {
        private String token;
        private String baseUrl = DEFAULT_BASE_URL;
        private HttpClient httpClient;
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private Duration maxRetryDelay = DEFAULT_MAX_RETRY_DELAY;
        private Duration timeout = DEFAULT_TIMEOUT;
        private Sleeper sleeper = duration -> Thread.sleep(duration.toMillis());
        private Clock clock = Clock.systemUTC();
        private String userAgent = SDK_USER_AGENT;
        private Function<String, String> envLookup;

        private Builder() {
        }

        public Builder token(String token) {
            this.token = token;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.token = apiKey;
            return this;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl must not be null");
            return this;
        }

        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            if (maxRetries < 0) {
                throw new IllegalArgumentException("maxRetries must be >= 0");
            }
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder maxRetryDelay(Duration maxRetryDelay) {
            Objects.requireNonNull(maxRetryDelay, "maxRetryDelay must not be null");
            if (maxRetryDelay.isNegative()) {
                throw new IllegalArgumentException("maxRetryDelay must not be negative");
            }
            this.maxRetryDelay = maxRetryDelay;
            return this;
        }

        public Builder timeout(Duration timeout) {
            Objects.requireNonNull(timeout, "timeout must not be null");
            if (timeout.isNegative() || timeout.isZero()) {
                throw new IllegalArgumentException("timeout must be positive");
            }
            this.timeout = timeout;
            return this;
        }

        public Builder sleeper(Sleeper sleeper) {
            this.sleeper = Objects.requireNonNull(sleeper, "sleeper must not be null");
            return this;
        }

        public Builder clock(Clock clock) {
            this.clock = Objects.requireNonNull(clock, "clock must not be null");
            return this;
        }

        public Builder userAgent(String userAgent) {
            this.userAgent = Objects.requireNonNull(userAgent, "userAgent must not be null");
            return this;
        }

        Builder envLookup(Function<String, String> envLookup) {
            this.envLookup = envLookup;
            return this;
        }

        public DataForStartupsClient build() {
            return new DataForStartupsClient(this);
        }
    }
}
