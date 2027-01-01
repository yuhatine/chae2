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
Result: `BUILD SUCCESS`, `Tests run: 70, Failures: 0, Errors: 0, Skipped: 0` across 15 test classes:

- `UpstreamParamsTest` (7): slug tokens, aliases, defaults, cache keys, invalid values, identifier extraction (including `s2.shinigami.mx`), clamping.
- `ShinigamiClientTest` (11): upstream paths/queries, cover rewriting, popular cursor/positions, recommendations, taxonomies/filters, detail/similar/reviews/home, retcode error redaction, 404 mapping, chapter `all` loop bound, chapter image proxy rewriting.
- `CircuitBreakerTest` (1).
- `ProxyLoaderTest` (4): URL with credentials, SOCKS5, `host:port:user:pass`, comments, redacted diagnostics, strict/lenient, missing file.
- `ProxyPoolTest` (2): a blocked proxy returning 403 is rotated away and cooled down while the healthy proxy succeeds; direct mode does not retry an upstream 403.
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

## 6. Upstream domain update (verified 2026-12-24)

Shinigami moved its public site from `s1.shinigami.mx` to `s2.shinigami.mx` (`s1` now returns HTTP 301 to `s2`). The API base `https://api.shinigami.io/v1` and CDN `https://cdn.shinigami.gg` remain the working endpoints.

Changes made:

- Default `SHINIGAMI_SITE_URL` is now `https://s2.shinigami.mx` in `ChaeProperties`, `application.yaml`, `.env.example` and the local `.env`.
- `UpstreamParams` accepts URLs on `s2.shinigami.mx`, `s1.shinigami.mx`, `shinigami.mx` and `www.shinigami.mx` for series/chapter identifier extraction.
- `ProxyPool` now treats HTTP 403/407/429 responses from a configured proxy as proxy failures: the proxy is cooled down and the safe GET is retried through the next proxy (direct mode never retries an upstream 403). The local `proxies.txt` has 3000 HTTP proxies of which roughly 15% return Cloudflare 403 HTML pages; previously a single such response failed the whole home aggregation.

Before the fix (local `.env` with `proxies.txt`): `GET /v1/home?limit=2` -> `502 upstream_error`, log `upstream failure error=upstream request failed: upstream returned status 403` (3/3 attempts).

After the fix, against the live upstream:

| Check | Result |
| --- | --- |
| `mvn -B test` | `Tests run: 70, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` |
| Direct mode `GET /v1/home?limit=2` (3 attempts) | `200` 3/3; `hero=15 recommendations=13 popularDaily=2 projects=2 latestUpdates=2` |
| Direct mode `series[0].url` | `https://s2.shinigami.mx/series/3d7cb9bd-9ecf-44ed-9ad0-1c714b06d218` |
| Proxy mode `GET /v1/home?limit=2` (10 attempts after fix) | `200` 10/10, no errors in log |
| Proxy mode `GET /v1/home` (15 more) | `200` 15/15 |
| Browser (Playwright Chromium) direct + proxy, home -> series -> reader | **26/26 checks passed**; home hero present, 22 series cards, covers from `/cdn-img/proxy/...`, series chapters shown, reader first image loaded |
| Image proxy `GET /cdn-img/proxy/{hash}` | `200 image/webp`, 73,190 bytes, valid WebP 850x527 |

## 7. Known environment limitations

- `WebFetch` refused arbitrary hosts in this environment; framework compatibility was verified from the published Maven Central POMs and by compiling/running the application instead of fetching documentation pages.
- The live upstream (`api.shinigami.io` / `cdn.shinigami.gg`) was used for end-to-end smoke checks; deterministic contract tests use local fixture servers.
- Repository visibility is managed on GitHub, not by the application.


## 8. Update verification (2027-01-01)

Changes verified before the v1.1.0 release: proxy direct-egress fallback and
error-panel fix, reader chrome redesign (hidden-by-default top bar, floating
navigation pill, first/last-page skip arrows), parameter-only navigation
re-rendering (pagination, popular period tabs, series and chapter changes),
brand logo, SEO/GEO metadata, per-language dynamic SEO with hreflang, root
HTML-by-default negotiation for social crawlers, and the reorganized
responsive settings page with switch toggles.

| Check | Result |
| --- | --- |
| `mvn -B verify` | `Tests run: 72, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` |
| `GET /` (plain curl) | `200 text/html`, title/Open Graph/Twitter Card/JSON-LD/hreflang in initial HTML |
| `GET /` (WhatsApp user agent) | `200 text/html` |
| `GET /` (`Accept-Language: id-ID`) | `<html lang="id-ID">`, Indonesian title |
| `GET /` (`Accept: application/json`) | `200` service metadata JSON |
| `GET /v1/home?limit=2` | `200`, catalog populated |
| `GET /v1/series?page=1..3&limit=1` | distinct first item per page |
| `GET /robots.txt`, `/sitemap.xml` (56 URLs), `/llms.txt`, `/llms-full.txt`, `/manifest.webmanifest` | `200` |
| `GET /settings`, `/chae/logo.svg`, `/chae/og-image.png` | `200` |
| `GET /healthz`, `/readyz` | `200` |

Reader, pagination, settings and toggle interactions were additionally
verified with real clicks in headless Chrome against a test instance and the
live site (mobile and desktop) during development of each change.
