# Verification Record

All commands below were executed in this environment on 2026-12-23 (UTC). Results are copied from the actual command output.

## Environment

| Tool | Version |
| --- | --- |
| Java | OpenJDK 25.0.5.1 (LTS) |
| Maven | Apache Maven 3.8.7 |
| Spring Boot | 4.2.1 |
| Vaadin Flow | 25.4.1 |
| OkHttp | 5.5.1 (`okhttp-jvm`) |
| ICU4J | 79.1 |
| Go (baseline only, not a target dependency) | go1.27.5 |
| Node (browser verification tooling only) | v26.15.1 |
| Playwright | @playwright/test 1.66.1 (Chromium 1260) |

## 1. Legacy baselines

```sh
cd /root/comic-api && go build ./... && go test ./...
```
Result: PASS (cache, config, httpserver, images, proxy, security, service, upstream/shinigami all `ok`).

Legacy Chae Next.js checks were already recorded in the repository history: `npm run check` (Prettier, ESLint, tsc, 73 Vitest tests, production build) and `npx playwright test` (61 tests) both passed on commit `3548aac`.

## 2. Java build and tests

```sh
cd /root/chae && mvn -B verify
```
Result: `BUILD SUCCESS`, `Tests run: 68, Failures: 0, Errors: 0, Skipped: 0` across 14 test classes:

- `UpstreamParamsTest` (7): slug tokens, aliases, defaults, cache keys, invalid values, identifier extraction, clamping.
- `ShinigamiClientTest` (11): upstream paths/queries, cover rewriting, popular cursor/positions, recommendations, taxonomies/filters, detail/similar/reviews/home, retcode error redaction, 404 mapping, chapter `all` loop bound, chapter image proxy rewriting.
- `CircuitBreakerTest` (1).
- `ProxyLoaderTest` (4): URL with credentials, SOCKS5, `host:port:user:pass`, comments, redacted diagnostics, strict/lenient, missing file.
- `ClientIpResolverTest` (7): untrusted peers, header precedence, trusted chains, Forwarded, malformed chains, IPv6, invalid CIDR.
- `RateLimiterTest` (3).
- `ImageRegistryTest` (5): canonicalization, rejection of untrusted/malformed URLs, HMAC register/resolve/expiry, bounded size, chapter image URL building.
- `ImageFetcherTest` (3): HTTPS image streaming, conditional headers, content-type rejection (HTML/SVG), oversize rejection, no redirect following, status mapping.
- `ResponseCacheTest` (3): coalescing, failure propagation, eviction.
- `RateLimitFilterTest` (3): quota, trusted proxy resolution, invalid client address, UI traffic excluded.
- `ApiContractTest` (7): full Spring context with fixture upstream; root metadata, health, all 14 catalog/series/chapter routes, request-id correlation, invalid queries/identifiers, 404/405 envelopes, image proxy error codes, security headers and CORS.
- `PreferencesTest` (6): defaults, legacy `brutal`/`classic` migration, normalization/clamping, corrupt input, versioned storage round-trip, data saver prefetch.
- `LibraryRecordTest` (4): record validation, corrupt records, new-chapter detection, export/import round-trip and version validation.
- `LocalesAndMessagesTest` (4): four locales, cookie/Accept-Language negotiation, legacy locale prefix stripping, identical message keys across all four bundles and ICU plural formatting.

## 3. Production build and startup

```sh
cd /root/chae && mvn -B -Pproduction -DskipTests package
```
Result: `BUILD SUCCESS`; `target/chae.jar` (102 MB) contains `META-INF/VAADIN/webapp` with the compiled Vaadin production bundle.

```sh
IMAGE_HMAC_KEY=$(printf 'ab%.0s' {1..32}) PORT=8082 java -jar target/chae.jar
```
Startup log: `Tomcat started on port 8082 (http) with context path '/'` and `Started ChaeApplication in 2.974 seconds` (earlier runs measured 2.837 and 3.113 seconds).

| Probe | Result |
| --- | --- |
| `GET /healthz` | `200 {"ok":true,"status":"live"}` |
| `GET /readyz` | `200 {"ok":true,"status":"ready"}` |
| `GET /` with `Accept: application/json` | `200` metadata JSON |
| `GET /` with `Accept: text/html` | `200 text/html;charset=utf-8` Vaadin production app |
| `GET /` with `Cookie: NEXT_LOCALE=ja-JP` | `<html lang="ja-JP">` |
| `GET /chae/chae.css` | `200 text/css` |
| `GET /v1/home?limit=2` | `200` with real upstream data |
| `GET /no-such-route` (Accept: text/html) | `404` (Vaadin not-found view) |
| `GET /v1/does-not-exist` | `404 {"ok":false,...,"error":{"code":"not_found",...}}` |
| `POST /v1/home` | `405 {"ok":false,...,"error":{"code":"method_not_allowed",...}}` |
| `OPTIONS /v1/home` with allowed origin | `204` |
| `GET /cdn-img/proxy/{hash}` (real chapter image) | `200 image/jpeg`, 290,352 bytes; headers `Cache-Control: public, max-age=86400`, `X-Content-Type-Options: nosniff` |
| `GET /cdn-img/proxy/short` | `400 invalid_image_reference` |
| `GET /cdn-img/proxy/AAAA...` (43 chars, unknown) | `404 not_found` |
| `GET /ja-JP/series/abc?x=1` | `302` to `/series/abc?x=1` |

## 4. Performance observations (production JAR, live upstream)

| Measurement | Result |
| --- | --- |
| Process RSS after test activity | 437,736 KiB (~428 MiB) |
| Startup | ~2.8-3.1 s |
| `/healthz` | 1-3 ms |
| `/v1/home?limit=5` first (upstream) | 580 ms |
| `/v1/home?limit=5` cached | 3-4 ms |
| `/v1/series?limit=5` | 17 ms first, 2 ms cached |
| `/v1/filters` cached | ~2 ms |
| `/v1/series/{id}` cached | 2-3 ms |
| `/` HTML document | ~3 ms |

## 5. Browser verification (production JAR)

A Playwright suite against `http://127.0.0.1:8082` (production mode) verified 80 checks covering:

- default Monochrome style, Neobrutalism tokens (0px radius, dark background), dark theme, Monochrome active-nav underline;
- all four locales (titles and `<html lang>` for en-US, id-ID, ja-JP, es-ES);
- mobile 360x800: no horizontal overflow, mobile menu visible, desktop nav hidden, mobile menu nav links and Data Saver persistence;
- vertical reader: pages rendered, proxy image paths, first image loaded, progress label, zoom (pinch enabled and zoom API), no page errors;
- paged reader: single page, prefetch count, keyboard next/previous;
- progress: scroll to page 3 stores IndexedDB progress, label updates, reload shows resume banner, "Continue at page 3" restores position and dismisses the banner;
- auto-scroll: Start moves the page, manual wheel pauses it and shows the localized notice;
- Data Saver: notice shown and prefetch disabled;
- search: text query + "Show results" navigates to `/search?q=sword` and renders results;
- series: 30-chapter page, "Oldest first" reorders to Chapter 1, "Load more chapters" appends to 60;
- library: legacy IndexedDB record hydrated, refresh updates metadata from the API, detects a new chapter badge, status "Library is up to date"; export produces `{version:1, product:"chae", items:[...]}`; import validates and replaces the library with the success notice; clear library empties it;
- settings: live visual-style switch persists, theme toggle, Data Saver checkbox persistence, locale switch to Japanese reloads in `ja-JP`;
- reader image error overlay + retry;
- offline banner shown/hidden on offline/online events;
- no horizontal overflow at 360x800, 430x930, 768x1024, 1366x768 and 1600x1000 across home, search, popular, series, library, settings and reader.

Final result: **80/80 passed** (exit code 0).

## 6. Known environment limitations

- `WebFetch` refused arbitrary hosts in this environment; framework compatibility was verified from the published Maven Central POMs and by compiling/running the application instead of fetching documentation pages.
- The live upstream (`api.shinigami.io` / `cdn.shinigami.gg`) was used for end-to-end smoke checks; deterministic contract tests use local fixture servers.
- Repository visibility is managed on GitHub, not by the application.
