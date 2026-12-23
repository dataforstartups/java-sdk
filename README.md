# DataForStartups Java SDK

Official Java 17+ SDK for the [DataForStartups](https://dataforstartups.io) Public REST API.

## Installation

Add the Maven dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>io.dataforstartups</groupId>
    <artifactId>dataforstartups-sdk</artifactId>
    <version>0.1.0</version>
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

        // Or iterate across all pages automatically
        List<Map<String, Object>> allRows = client.queryAll("startup-directories", request);

        // 4. Export a dataset (paid plans) and download the archive
        ExportResponse export = client.exportDataset("startup-directories", ExportRequest.csv());
        String exportId = export.getUrl().substring(export.getUrl().lastIndexOf('/') + 1);
        String csv = client.downloadExport(exportId);
    }
}
```

## Authentication

Tokens are resolved in the following order:

1. Explicit `.token("...")` or `.apiKey("...")` on `DataForStartupsClient.builder()`
2. `DATAFORSTARTUPS_API_KEY` environment variable
3. `DFS_TOKEN` environment variable
4. `DATAFORSTARTUPS_TOKEN` environment variable

## Error Handling

All API errors throw typed subclasses of `DataForStartupsException` (never leaking `Authorization` headers or tokens):

- `AuthenticationException` (`401` / `403`)
- `PaymentRequiredException` (`402`, exposes `getCheckoutUrl()`)
- `RateLimitException` (`429`, exposes `getRetryAfterSeconds()` and `getRetryAfter()`)
- `NotFoundException` (`404`)
- `InvalidRequestException` (`400`)

## Retries & Rate Limits

- Safe reads (`GET` endpoints and `POST /v1/datasets/{dataset}/query`) automatically retry up to `maxRetries` (default `2`) on `429`, `502`, `503`, and `504`, honoring `Retry-After` (delta-seconds or HTTP-date).
- If `Retry-After` exceeds `maxRetryDelay` (default `10s`), the client fails fast with `RateLimitException` instead of sleeping for a capped duration.
- `exportDataset` (`POST /v1/datasets/{dataset}/export`) is **never** retried automatically.

## Development

```bash
cd openapi && sha256sum -c contract.sha256 && cd ..
mvn -B test
```

## License

MIT License. Copyright (c) 2026 DataForStartups.
