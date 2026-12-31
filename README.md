# DataForStartups Java SDK

Official Java 17+ SDK for the [DataForStartups](https://dataforstartups.io) Public REST API.

## Installation

The SDK is not on Maven Central yet. Build it from source with JDK 17 or newer and Maven:

```bash
git clone https://github.com/dataforstartups/java-sdk.git
cd java-sdk
mvn install
```

Then add it to your `pom.xml`:

```xml
<dependency>
    <groupId>io.dataforstartups</groupId>
    <artifactId>dataforstartups-sdk</artifactId>
    <version>0.2.0</version>
</dependency>
```

## Quick Start

```java
import io.dataforstartups.sdk.*;

import java.util.List;
import java.util.Map;

public class Example {
    public static void main(String[] args) {
        // Reads DATAFORSTARTUPS_API_KEY, DFS_TOKEN, or DATAFORSTARTUPS_TOKEN if token() is omitted
        DataForStartupsClient client = DataForStartupsClient.builder()
                .token(System.getenv("DATAFORSTARTUPS_API_KEY"))
                .build();

        // 1. List available datasets
        List<DatasetSummary> datasets = client.listDatasets();

        // 2. Describe a dataset's fields and allowed enum values
        DatasetDescription description = client.describeDataset("startup-directories");

        // 3. Query rows with filters, sorting, and pagination
        QueryRequest request = QueryRequest.builder()
                .filter("cost", "free")
                .filter("status", "live")
                .filter("requires_backlink", false)
                .sort("last_verified")
                .limit(25)
                .build();

        QueryResponse page = client.queryDataset("startup-directories", request);

        // Or get the rows of all pages. Each one counts towards your month
        List<Map<String, Object>> allRows = client.queryAll("startup-directories", request);

        // 4. Export a dataset (paid plans) and download the file
        ExportResponse export = client.exportDataset("startup-directories", ExportRequest.csv());
        String exportId = export.getUrl().substring(export.getUrl().lastIndexOf('/') + 1);
        String csv = client.downloadExport(exportId);
    }
}
```

## Datasets and rows

There are 11 datasets: `startup-directories`, `mcp-directories`, `design-directories`, `mac-app-directories`, `startup-credits`, `oss-perks`, `angel-investors`, `ambassador-programs`, `founder-posts`, `ugc-posts` and `x-launches`. A new dataset works without a new version of this SDK.

| Plan | Rows a month |
| --- | --- |
| Free | 300 |
| Founder, Lifetime | 3,000 |
| Team | 10,000 |

- Every row you get counts, also one you got before. The rows of an export count too.
- The Free plan gets 25 rows each of `founder-posts` and `ugc-posts`. Keep `limit` at 25 or lower for these two. `isPreviewLimited()` is then true.
- Exports need a paid plan. A download link works for 15 minutes and 3 downloads.
- When fewer rows are left than you asked for, you get those. The next call fails with `row_limit_reached`.

## Authentication

Tokens are resolved in the following order:

1. Explicit `.token("...")` or `.apiKey("...")` on `DataForStartupsClient.builder()`
2. `DATAFORSTARTUPS_API_KEY` environment variable
3. `DFS_TOKEN` environment variable
4. `DATAFORSTARTUPS_TOKEN` environment variable

## Error Handling

All API errors throw typed subclasses of `DataForStartupsException` (never leaking `Authorization` headers or tokens):

- `AuthenticationException` (`401` / `403`)
- `PaymentRequiredException` (`402`, exposes `getCheckoutUrl()` and `getResetsAt()`). `getErrorCode()` is `payment_required` when your plan does not include it, or `row_limit_reached` when you used the rows of this month or a file needs more than you have left.
- `RateLimitException` (`429`, exposes `getRetryAfterSeconds()` and `getRetryAfter()`)
- `NotFoundException` (`404`)
- `InvalidRequestException` (`400`)

`getErrorCode()` is always the code the API sent, also one this SDK does not know.

When a later page fails, `queryAll` throws, but the rows it already got are in the exception:

```java
List<Map<String, Object>> rows;
try {
    rows = client.queryAll("angel-investors", request);
} catch (DataForStartupsException e) {
    rows = e.getPartialRows();
    // Send this as the cursor later to go on without paying for the same rows again
    String cursor = e.getResumeCursor();
}
```

`iterateQuery` fetches a page only when you need it, so you already have the earlier rows.

## Retries & Rate Limits

- Safe reads (`GET` endpoints and `POST /v1/datasets/{dataset}/query`) automatically retry up to `maxRetries` (default `2`) on `429`, `502`, `503`, and `504`, honoring `Retry-After` (delta-seconds or HTTP-date).
- If `Retry-After` exceeds `maxRetryDelay` (default `10s`), the client fails fast with `RateLimitException` instead of sleeping for a capped duration.
- The API answers too many calls with `Retry-After: 60`. That is longer than the default `maxRetryDelay`, so you get `RateLimitException` right away. Set `maxRetryDelay` to 60 seconds or more to wait instead.
- `exportDataset` (`POST /v1/datasets/{dataset}/export`) is **never** retried automatically.

## Development

```bash
cd openapi && sha256sum -c contract.sha256 && cd ..
mvn -B test
```

## License

MIT License. Copyright (c) 2026 DataForStartups.
