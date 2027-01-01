# Chae

Chae is a calm, editorial comic discovery, library and reading application. This repository contains the complete product as **one Spring Boot application**: the REST API and the Vaadin Flow user interface run in the same JVM and share the same application and domain services.

Live site: https://chae.yuhatine.cv

Previously the REST API lived in a separate Go/Echo repository (`yuhatine/comic-api`) and the UI in a Next.js application. Both were replaced by this single Java codebase; the migration inventories are kept in `docs/migration/`.

## Stack and exact versions

| Component | Version |
| --- | --- |
| Java | 25 (OpenJDK 25 LTS) |
| Spring Boot | 4.2.1 |
| Vaadin Flow | 25.4.1 (`vaadin-spring-boot-starter`) |
| Maven | 3.8.7+ |
| OkHttp (proxy-aware outbound HTTP) | 5.5.1 (`okhttp-jvm`) |
| ICU4J (message plural formatting) | 79.1 |

Vaadin 25.4.1 is built against Spring Boot 4.2.1; the versions are aligned so there is a single Spring Boot dependency management tree. Maven is used because no repository constraint favored Gradle.

## Architecture

Base package: `cv.yuhatine.chae`.

```
api/              REST controllers, query parsing, envelopes, filters, exception mapping
application/    CatalogService (cached use cases), ImageProxyService
domain/           Series, Chapter, Taxonomy, Review, Pagination, FilterOptions, Home, ...
infrastructure/
  upstream/       ShinigamiClient, JSON value conversion, Normalizer, query aliases, circuit breaker
  images/         ImageRegistry (HMAC-SHA-256), ImageFetcher, ImageService
  proxy/          ProxyLoader, ProxyEndpoint, ProxyPool (HTTP/HTTPS/SOCKS5 outbound proxies)
  security/       ClientIpResolver (trusted proxy CIDRs), RateLimiter
  cache/          ResponseCache (bounded TTL + request coalescing)
ui/               Vaadin Flow views, MainLayout, ChaeAppShell, localization, storage bridge
config/           ChaeProperties, AppConfig, LocalizationConfig
```

Key rules:

- Vaadin views call `CatalogService` and `ImageProxyService` directly; they never call this application's REST endpoints over loopback.
- REST endpoints remain available to external clients with the original contract under `/v1` and the image proxy at `/cdn-img/proxy/{hash}`.
- Upstream provider payloads are never exposed; provider JSON is normalized into public DTOs.
- The browser remains the canonical store for preferences, library and reading progress.

## Requirements

- JDK 25.
- Maven 3.8.7 or newer.
- For production builds, Vaadin's frontend tooling downloads or uses Node.js at build time only. Node is **not** required at runtime.

## Build, test and run

```sh
# Compile and run all tests
mvn -B verify

# Development mode (Vaadin dev server, hot reload)
SPRING_PROFILES_ACTIVE=default IMAGE_HMAC_KEY=$(openssl rand -hex 32) mvn spring-boot:run

# Production package (includes the compiled Vaadin frontend bundle)
mvn -B -Pproduction -DskipTests package
```

### Run the production JAR

The application is a standard executable Spring Boot JAR. Build it with the `-Pproduction` command above, then run it with `java -jar`:

```sh
java -jar target/chae.jar
```

The application listens on port `8080` by default and serves both the REST API and the Vaadin UI from that single process. Typical overrides:

```sh
# Choose a port and a persistent image HMAC key (64 hex characters)
PORT=8080 IMAGE_HMAC_KEY=$(openssl rand -hex 32) java -jar target/chae.jar

# Keep the legacy LISTEN_ADDR form (":8080" or "host:port")
LISTEN_ADDR=:8080 java -jar target/chae.jar
```

- `IMAGE_HMAC_KEY` is optional: when unset an ephemeral key is generated (with a startup warning) and image proxy references become invalid after restart.
- `proxies.txt` in the working directory is picked up automatically (`PROXY_FILE` overrides the path).
- `LISTEN_ADDR` remains supported; `PORT` overrides the port and `LISTEN_ADDR_IP` overrides the bind address.
- A plain `mvn package` (without `-Pproduction`) produces a development-mode JAR that expects Vaadin dev tooling; use the `-Pproduction` JAR for running and deployment.

Verify the running process:

```sh
curl http://127.0.0.1:8080/healthz
# {"ok":true,"status":"live"}
curl http://127.0.0.1:8080/readyz
# {"ok":true,"status":"ready"}
curl -H 'Accept: application/json' http://127.0.0.1:8080/
```

### Health checks

- `GET /healthz` - liveness: `{"ok":true,"status":"live"}`.
- `GET /readyz` - readiness: `200 {"ok":true,"status":"ready"}` or `503 {"ok":false,"status":"not_ready","reason":"..."}` when no outbound proxy is healthy or the upstream circuit is open.
- Spring Boot Actuator health is also available at `/actuator/health`.

## Configuration

Every variable has a safe default. Copy `.env.example` and export the values, or pass Spring properties (`--chae.upstream.api-base=...`). See `ChaeProperties` for the complete typed mapping.

### Listener and limits

| Variable | Default | Meaning |
| --- | --- | --- |
| `LISTEN_ADDR` / `PORT` / `LISTEN_ADDR_IP` | `:8080` / `8080` / `0.0.0.0` | HTTP listen address |
| `MAX_REQUEST_BODY_BYTES` | `4096` | Request body limit |
| `MAX_QUERY_LENGTH` | `2048` | Request URI limit |
| `INBOUND_CONCURRENCY` | `256` | Concurrent REST API requests |
| `UPSTREAM_CONCURRENCY` | `32` | Concurrent upstream API calls |
| `IMAGE_CONCURRENCY` | `24` | Concurrent image streams |

### Outbound proxy pool

| Variable | Default | Meaning |
| --- | --- | --- |
| `PROXY_FILE` | `proxies.txt` | Proxy list path (project root by default) |
| `PROXY_DIRECT` | `true` | Allow direct egress. With no proxy configured it is the only route; with proxies configured it is the fallback after every proxy attempt fails (including proxies answering 403/407/429), so a dead proxy pool cannot empty the catalog while the upstream is reachable. Set to `false` to require proxies and never egress directly. |
| `PROXY_COOLDOWN` | `30s` | Base cooldown after a proxy failure (extends up to 8x) |
| `PROXY_MAX_IDLE_CONNECTIONS` | `16` | Idle connections per proxy client |

Supported line formats in `proxies.txt`:
- `http://user:pass@host:port`, `https://...`, `socks5://...` (and `socks5h://`)
- `host:port:user:pass` (HTTP proxy)
- `host:port` (HTTP proxy without credentials)

Blank lines and lines starting with `#` or `;` are ignored. Invalid lines are skipped and reported with redacted diagnostics (never credentials). `proxies.txt` is gitignored; only `proxies.txt.example` is committed.

### Upstream API and CDN

| Variable | Default | Meaning |
| --- | --- | --- |
| `SHINIGAMI_SITE_URL` | `https://s2.shinigami.mx` | Site URL for public links and upstream Referer/Origin (the legacy `s1.shinigami.mx` domain redirects to `s2`) |
| `SHINIGAMI_API_BASE` | `https://api.shinigami.io/v1` | Upstream API base (HTTPS; loopback HTTP only for tests) |
| `SHINIGAMI_CDN_BASE` | `https://cdn.shinigami.gg` | Documented CDN base |
| `API_ALLOWED_HOSTS` | `api.shinigami.io` | Exact upstream API host allowlist |
| `CDN_ALLOWED_HOSTS` | `cdn.shinigami.gg` | Exact CDN host allowlist for image references |
| `UPSTREAM_TIMEOUT` | `15s` | Upstream API timeout |
| `IMAGE_TIMEOUT` | `30s` | Image fetch timeout |
| `MAX_UPSTREAM_BODY_BYTES` | `4194304` | Maximum upstream JSON body |
| `MAX_IMAGE_BYTES` | `26214400` | Maximum image size |
| `MAX_IMAGE_STREAMS` | `24` | Configured image stream ceiling |
| `UPSTREAM_ATTEMPTS` | `3` | Bounded retry attempts for safe GETs |
| `UPSTREAM_BACKOFF` | `150ms` | Base retry backoff |
| `CIRCUIT_FAILURE_THRESHOLD` | `5` | Failures before the upstream circuit opens |
| `CIRCUIT_COOLDOWN` | `20s` | Open-circuit cooldown |

### Image references

| Variable | Default | Meaning |
| --- | --- | --- |
| `IMAGE_HMAC_KEY` | empty | 64 hex characters or 32+ raw bytes. When unset an ephemeral key is generated and references break on restart (a warning is logged). |
| `IMAGE_HMAC_PREVIOUS_KEYS` | empty | Comma-separated previous keys accepted during key rotation |
| `IMAGE_REGISTRY_SIZE` | `200000` | Maximum hash-to-resource entries |
| `IMAGE_REGISTRY_TTL` | `168h` | Registry entry lifetime |

### Rate limiting and trusted proxies

| Variable | Default | Meaning |
| --- | --- | --- |
| `RATE_LIMIT_REQUESTS` | `60` | Requests per minute per client IP for JSON API surfaces |
| `IMAGE_RATE_LIMIT_REQUESTS` | `1200` | Requests per minute per client IP for image proxy bytes |
| `RATE_LIMIT_WINDOW` | `1m` | Window length |
| `RATE_LIMIT_MAX_IPS` | `100000` | Maximum tracked client addresses |
| `RATE_LIMIT_CLEANUP_INTERVAL` | `30s` | Expired-state cleanup interval |
| `TRUSTED_PROXY_CIDRS` | empty | Comma-separated CIDRs (or single IPs) of trusted reverse proxies |

`X-Forwarded-For`, `Forwarded`, `X-Real-IP`, `CF-Connecting-IP` and `True-Client-IP` are **ignored** unless the direct TCP peer is inside `TRUSTED_PROXY_CIDRS`. When trusted, precedence is `CF-Connecting-IP`, `True-Client-IP`, `X-Real-IP`, `Forwarded`, `X-Forwarded-For`; chain headers are walked from the nearest hop to the first untrusted address.

### Cache, CORS and logging

| Variable | Default | Meaning |
| --- | --- | --- |
| `CACHE_MAX_ENTRIES` / `CACHE_MAX_BYTES` | `5000` / `67108864` | Bounded response cache |
| `CACHE_TTL_HOME` | `60s` | Home aggregation |
| `CACHE_TTL_LIST` | `45s` | Catalog/search |
| `CACHE_TTL_POPULAR` | `120s` | Popular |
| `CACHE_TTL_TAXONOMY` | `300s` | Taxonomies, filters, recommendation lists |
| `CACHE_TTL_DETAIL` | `120s` | Series detail, similar, recommendation detail |
| `CACHE_TTL_REVIEWS` | `90s` | Reviews |
| `CACHE_TTL_CHAPTERS` | `60s` | Chapter list |
| `CACHE_TTL_CHAPTER` | `90s` | Chapter detail |
| `CACHE_TTL_IMAGE_METADATA` | `120s` | Reserved image metadata TTL |
| `CORS_ALLOWED_ORIGINS` | empty | Comma-separated exact origins; empty emits no CORS headers |
| `LOG_LEVEL` | `info` | `debug`, `info`, `warn`, `error` |

## REST API

All JSON endpoints are under `/v1`. Success responses are `{"ok":true,"data":...}`; errors are `{"ok":false,"requestId":"...","error":{"code":"...","message":"..."}}`. The full contract is in [docs/openapi.yaml](docs/openapi.yaml).

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/` | Vaadin UI by default; service metadata only for explicit JSON clients |
| GET | `/healthz` | Liveness |
| GET | `/readyz` | Readiness |
| GET | `/v1/home?limit=10` | Aggregated home page |
| GET | `/v1/series` | Catalog and search |
| GET | `/v1/series/latest` | Latest updates |
| GET | `/v1/series/new` | New series |
| GET | `/v1/series/popular?period=daily` | Popular by period |
| GET | `/v1/series/recommendations/lists` | Curated collections |
| GET | `/v1/series/recommendations/{slug}` | One collection |
| GET | `/v1/taxonomies/{type}` | Taxonomy listing |
| GET | `/v1/filters` | Filter discovery |
| GET | `/v1/series/{id}` | Series detail (UUID or supported site URL) |
| GET | `/v1/series/{id}/similar` | Similar series |
| GET | `/v1/series/{id}/reviews` | Public reviews |
| GET | `/v1/series/{id}/chapters` | Chapter listing (`all=true` retrieves up to 50 pages) |
| GET | `/v1/chapters/{id}` | Chapter detail with proxy image references |
| GET | `/cdn-img/proxy/{hash}` | Streams a validated CDN image |

Root negotiation: `GET /` returns the Vaadin application by default, including requests with no `Accept` header or `Accept: */*`, so browsers and social-media crawlers can read the HTML metadata. The service metadata JSON is returned only when a client explicitly prefers `Accept: application/json`. This is the only compatibility adapter created by merging the API and UI into one origin.

### Image privacy and security

- Upstream CDN hosts, raw CDN URLs, paths and filenames never appear in public JSON, logs, errors or redirects.
- Image URLs are HMAC-SHA-256 hashes over the canonical host and path, stored in a bounded registry with TTL and key rotation.
- Redirects are never followed. Content type must be a raster image (`image/jpeg`, `image/png`, `image/webp`, `image/avif`, `image/gif`); SVG and non-images are rejected. Bodies are streamed with a hard size limit and no full buffering.
- Outbound API and image traffic both use the proxy pool when proxies are configured.

## Vaadin user interface

| Route | Feature |
| --- | --- |
| `/` | Discover: hero, recommended reading, most read today, projects, latest updates |
| `/search` | Search + filters (type, status, format, subformat, genre, theme, author, artist, minimum chapters, sort, order), pagination, mobile filter dialog |
| `/popular` | Popular tabs (today/week/all time) with cursor load-more |
| `/recommendations` | Recommendation collections |
| `/recommendations/{slug}` | One collection |
| `/series/{id}` | Metadata, tags, stats, start/continue reading, save to library, chapters (sort + load more), reviews (spoilers collapsed), similar series |
| `/library` | Saved comics, new-chapter badge, continue/open actions, refresh, export/import, clear |
| `/reader/{seriesId}/{chapterId}` | Reader (see below) |
| `/settings` | All preferences (see below) |

### Reader

- Clean reading surface with no permanent chrome, identical on mobile and desktop: the site header/footer are hidden and all controls start hidden. Tapping/clicking the center of the screen toggles them together (scroll and pinch gestures do not trigger the toggle; reduced-motion preferences are respected).
- Top bar shows only the series title, chapter and page (`2/19`).
- Floating pill at the bottom center: previous/next chapter, previous/next page, chapter list, home, and reader controls (layout, auto-scroll, zoom, Data Saver). Unavailable chapter directions are disabled.
- Skip arrows at the bottom right, just above the pill, jump to the first/last page in both vertical and paged layouts.
- Vertical scroll and paged layouts, LTR/RTL paged direction, width/height page fit.
- Lazy image loading with reserved aspect ratio, per-page error + retry, first-page priority.
- Resume banner ("Continue at page N" / "Start from the beginning") from saved per-chapter progress.
- Auto-scroll: start/pause/resume/stop, speed 20-240 px/s, pauses on manual scroll, touch, navigation keys, or hidden tab, stops at chapter end.
- Opt-in pinch zoom (off by default): 100%-300%, zoom in/out/reset, keyboard `+` / `-` / `0`.
- Keyboard navigation in paged mode: `PageDown`/`Space`/arrow keys, `PageUp`, `Home`, `End`.
- Data Saver: uses low-resolution pages when available, disables prefetch, shows a notice.
- Prefetch 0-3 pages ahead in paged mode (ignored while Data Saver is on).
- Previous/next chapter navigation and progress label.
- Marks the latest chapter as seen in the library and saves progress as the visible page changes.

### Settings

Settings are grouped into cards (Appearance, Language, Reader, Images and data, Library, Accessibility, Privacy and storage) with a category nav (sticky pill bar on mobile, sticky sidebar on desktop). Every row pairs a label and short description with a consistent control; boolean preferences use switch toggles with On/Off labels, the auto-scroll slider shows its value, and controls are at least 44px touch targets. Preferences save automatically to the browser.

- Appearance: visual style (Monochrome default / Neobrutalism), theme (system/light/dark), reading surface (paper/ink), text size (100% / 112.5% / 125%).
- Language: `en-US`, `id-ID`, `ja-JP`, `es-ES`.
- Reader: layout, paged direction, page fit, auto-scroll speed, pinch zoom, keyboard shortcuts help.
- Images and data: Data Saver, page prefetch.
- Library: background refresh toggle, refresh interval (15/30/60/180 minutes), refresh now, open library.
- Accessibility: reduced motion (system/always), contrast (normal/strong), focus guidance.
- Privacy and storage: estimated storage usage, local-only statement, clear all local data (with confirmation), clear reader page cache.

### SEO and GEO

- Brand logo (monochrome rounded square with a bold white "C" and dot, like a comic panel balloon) as SVG plus PNG icons (32/180/192/512), wordmark, favicon, PWA manifest and a 1200x630 Open Graph image, shown in the site header next to "Chae.".
- Server-rendered head metadata on every page: title, description, canonical, robots, theme-color, keywords, author, favicon and touch icon, Open Graph, Twitter Card (`summary_large_image`) and JSON-LD (`WebSite` with `SearchAction`, `Organization` with logo, `WebApplication`). Route navigation keeps `og:title`, `twitter:title`, `og:url`, canonical and the tab title in sync.
- Metadata is dynamic per language: title, description, keywords, Open Graph/Twitter fields, `og:locale` (plus `og:locale:alternate`), JSON-LD `inLanguage` and `<html lang>` follow the selected locale (`NEXT_LOCALE` cookie, then `Accept-Language`, then `en-US`), with `hreflang` alternates for all four locales plus `x-default`.
- `GET /` returns HTML by default (including no `Accept` or `Accept: */*`), so WhatsApp, Telegram, X and other social crawlers can parse the Open Graph/Twitter metadata; the service metadata JSON is returned only for explicit `Accept: application/json` clients.
- `/robots.txt` allows the public site, disallows `/v1/`, `/cdn-img/`, `/library`, `/settings` and `/reader/`, and points at the sitemap. `/sitemap.xml` is generated dynamically (core pages, recommendation collections, currently popular series, each with `hreflang` alternates) and degrades to core pages when the upstream is unavailable.
- `/llms.txt` and `/llms-full.txt` describe Chae, its features, URL patterns and FAQ for AI assistants (GEO).
- Known limitation: per-series/chapter structured data (e.g. `ComicSeries`) is not embedded yet, because series pages render from upstream data inside Vaadin and the static shell metadata does not know which series is open.

### Localization

English (`en-US`, default), Indonesian (`id-ID`), Japanese (`ja-JP`) and Spanish (`es-ES`) are preserved from the original JSON message bundles (`src/main/resources/messages/*.json`) and formatted with ICU4J, including plural rules. Locale selection uses the `NEXT_LOCALE` cookie, then `Accept-Language`, then `en-US`. Legacy locale-prefixed deep links such as `/en-US/series/{id}` redirect to the canonical route and apply the locale.

### Visual styles

- **Monochrome** (default): white/black/neutral editorial surfaces, fine rules, underlined active navigation, soft elevation, 2/3/5px radii.
- **Neobrutalism**: `#f4f4f0`/`#0b0b0b` high contrast, square geometry, 2px+ outlines, weight-800 headings, inverted active navigation, hard offset shadows. Both have complete light and dark variants and no color accents.

The selected style is applied to `<html data-style="...">` by a pre-paint inline script and by the Java UI state, and persists across routes, reloads and locales. The legacy `brutal` and `classic` values migrate to `neobrutalism` and `monochrome` respectively.

## Data, migration, backup and restore

Chae has no accounts and no server-side database. The browser is the canonical store, using the same storage as the previous client:

- `localStorage["chae-preferences"]` - preferences, schema version 3 (`{state:{...}, version:3}`).
- IndexedDB `chae-library` / store `series` - saved comics (schema v1, key `id`).
- IndexedDB `chae-progress` / store `progress` - reading progress per chapter (key `chapterId`).
- `localStorage["chae-library-last-refresh"]` - last automatic refresh timestamp.

On every page load a small typed bridge (`src/main/frontend/chae-bridge.js`) reads these stores, the server normalizes the payload idempotently (invalid records are skipped, never silently resetting valid fields), and all changes are written back to the same stores. Existing Chae users therefore keep saved comics, reading progress, preferences, locale, visual style and reader settings with no manual step.

- **Export:** Library > Export library downloads `chae-library-YYYY-MM-DD.json` in `{version:1, product:"chae", exportedAt, items}` format.
- **Import:** Library > Import library validates the version and every record before replacing the library.
- **Backup:** keep the exported JSON (and, if desired, the `localStorage["chae-preferences"]` value).
- **Restore:** import the JSON in Library; preferences are restored by restoring the storage key in the browser.
- **Clear:** Settings > Clear all local data removes settings, library and progress after confirmation.

## Deployment

One Spring Boot JAR can be deployed behind Nginx or Cloudflare Tunnel:

1. Set `IMAGE_HMAC_KEY` to 64 hex characters (persist it; changing it invalidates previously shared image URLs).
2. Mount `proxies.txt` outside Git at `PROXY_FILE` if outbound proxies are needed; set `PROXY_DIRECT=false` when proxies are mandatory.
3. Configure `TRUSTED_PROXY_CIDRS` for the immediate reverse proxy/Cloudflare Tunnel networks so the rate limiter sees real client IPs.
4. Terminate TLS at the reverse proxy and forward to the application port.
5. Health checks: `/healthz` and `/readyz`.
6. Optional environment variables: see the tables above; `.env.example` is a complete template.
7. The application supports graceful shutdown (`server.shutdown=graceful`). No session affinity is required beyond a single instance; Vaadin sessions are in-memory and expire with normal servlet session timeouts.

CI: `.github/workflows/ci.yml` runs `mvn -B -ntp verify`, builds the production artifact with `-Pproduction`, uploads `target/chae.jar`, and scans tracked files for accidental secrets.

## Testing

```sh
mvn -B verify
mvn -B -Pproduction -DskipTests package
```

- Unit tests cover query aliases/defaults, identifier extraction, normalization, proxy file parsing, trusted-proxy client IP resolution, rate limiting, cache coalescing, circuit breaker, HMAC image registry/canonicalization, image fetching security, preferences/library/export normalization, and message-bundle parity.
- Integration tests (`ApiContractTest`) boot the full Spring context and exercise every REST route, error envelopes, invalid queries, image error mapping, security headers and CORS against a fixture upstream.
- Browser verification against the production JAR is recorded in `docs/verification.md`.

## Known limitations

- The upstream Shinigami API is a third-party service; responses depend on its availability and are cached with bounded TTLs.
- The image registry is in-memory: hashes issued before a restart remain resolvable only for entries re-registered by a fresh catalog/chapter response, unless the same `IMAGE_HMAC_KEY` is reused with the cached responses. Persist and reuse `IMAGE_HMAC_KEY`; the registry is repopulated as comics are fetched.
- Browser storage is per browser/device; there is no account synchronization (matching the original product).
- `GET /` returns the UI by default and the API metadata JSON only for explicit JSON clients, because both previously lived on separate origins.
- Vaadin client-side runtime behavior (auto-scroll, pinch zoom, image visibility, error retry, storage bridge) is implemented in small typed JS modules; business logic and persistence stay in Java.
- Unknown Vaadin UI routes render the localized not-found view inside the SPA; the HTTP status is set to 404 on the initial document request.

## License

MIT. See [LICENSE](LICENSE).
