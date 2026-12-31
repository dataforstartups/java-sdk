# Changelog

All notable changes to this project will be documented in this file.

## [0.2.0] - 2026-12-31

Works with version 1.1.0 of the API.

### Added
- The four new datasets, `ambassador-programs`, `founder-posts`, `ugc-posts` and `angel-investors`, are in the bundled API contract.
- `getAccess()` on `DatasetSummary` and `DatasetDescription`, and `isPreviewLimited()` on `QueryResponse`.
- `PaymentRequiredException.getResetsAt()` says when you get new rows after `row_limit_reached`.
- When a later page fails in `queryAll`, the exception has the rows it already got in `getPartialRows()`, and `getResumeCursor()` to go on.
- A daily check that the bundled API contract still matches the live API.

### Changed
- The public constructors of `DatasetSummary`, `DatasetDescription`, `QueryResponse` and `PaymentRequiredException` take the new values too.
- The README explains the rows a month of each plan, the 15 minutes and 3 downloads of an export link, and how to install from source.

## [0.1.0] - 2026-12-23

### Added
- Initial release of `io.dataforstartups:dataforstartups-sdk` targeting Java 17+.
- `DataForStartupsClient` with builder configuration (`token`/`apiKey`, `baseUrl`, `httpClient`, `maxRetries`, `maxRetryDelay`, `sleeper`, `timeout`, `clock`).
- Support for all DataForStartups REST endpoints: `listDatasets`, `describeDataset`, `queryDataset`, `queryDirectories`, `queryAll`, `iterateQuery`, `exportDataset`, `downloadExport`, and `getAuthProviders`.
- Typed models (`DatasetSummary`, `DatasetDescription`, `FieldDescriptor`, `QueryRequest`, `QueryResponse`, `ExportRequest`, `ExportResponse`, `AuthProvidersResponse`) and typed exceptions (`AuthenticationException`, `PaymentRequiredException`, `RateLimitException`, `NotFoundException`, `InvalidRequestException`).
- Multi-page cursor pagination continuing across empty pages when `next_cursor` advances, safe-read retry handling honoring `Retry-After` with fail-fast above `maxRetryDelay`, and non-retried `exportDataset`.
- Pinned OpenAPI contract (`openapi/openapi.json` and `openapi/contract.sha256`) and GitHub Actions CI workflow.
