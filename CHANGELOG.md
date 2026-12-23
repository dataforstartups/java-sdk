# Changelog

All notable changes to this project will be documented in this file.

## [0.1.0] - 2026-12-23

### Added
- Initial release of `io.dataforstartups:dataforstartups-sdk` targeting Java 17+.
- `DataForStartupsClient` with builder configuration (`token`/`apiKey`, `baseUrl`, `httpClient`, `maxRetries`, `maxRetryDelay`, `sleeper`, `timeout`, `clock`).
- Support for all DataForStartups REST endpoints: `listDatasets`, `describeDataset`, `queryDataset`, `queryDirectories`, `queryAll`, `iterateQuery`, `exportDataset`, `downloadExport`, and `getAuthProviders`.
- Typed models (`DatasetSummary`, `DatasetDescription`, `FieldDescriptor`, `QueryRequest`, `QueryResponse`, `ExportRequest`, `ExportResponse`, `AuthProvidersResponse`) and typed exceptions (`AuthenticationException`, `PaymentRequiredException`, `RateLimitException`, `NotFoundException`, `InvalidRequestException`).
- Multi-page cursor pagination continuing across empty pages when `next_cursor` advances, safe-read retry handling honoring `Retry-After` with fail-fast above `maxRetryDelay`, and non-retried `exportDataset`.
- Pinned OpenAPI contract (`openapi/openapi.json` and `openapi/contract.sha256`) and GitHub Actions CI workflow.
