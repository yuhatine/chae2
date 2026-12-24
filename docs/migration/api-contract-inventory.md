# API Contract Inventory

Source of truth: the Go/Echo implementation at `yuhatine/comic-api` `9803c19` and `docs/openapi.yaml`. Every behavior below is implemented in the Java application.

## Envelope

- Success: `{"ok": true, "data": ...}` with HTTP 200.
- Error: `{"ok": false, "requestId": "<16 hex chars>", "error": {"code": "...", "message": "..."}}`.
- `requestId` is set from the `X-Request-ID` response header generated per request.
- Unknown route: 404 `not_found` ("The requested route was not found.").
- Wrong method: 405 `method_not_allowed` ("The requested method is not allowed.").
- Body/URI limit: 413 `request_too_large` / 400 `request_too_large` for long request URI.
- Panic: 500 `internal_error` ("An internal error occurred.").

## Routes (GET only)

| Path | Query | Behavior |
| --- | --- | --- |
| `/` | - | Metadata: `ok`, `apiVersion: "v1"`, `status: "ok"`, `requestId`, `routes` map (`metadata`, `api`, `imageProxy`, `liveness`, `readiness`) |
| `/healthz` | - | `{"ok":true,"status":"live"}` |
| `/readyz` | - | `{"ok":true,"status":"ready"}` or 503 `{"ok":false,"status":"not_ready","reason":"..."}` |
| `/v1/home` | `limit` (default 10, clamped 1..30) | Aggregated `Home` |
| `/v1/series` | catalog parameters | `SeriesList` |
| `/v1/series/latest` | catalog parameters, default sort `latest` | `SeriesList` |
| `/v1/series/new` | catalog parameters, default sort `new_manga` | `SeriesList` |
| `/v1/series/popular` | `period` (daily/weekly/all_time, default daily), `cursor`, `limit` (default 24, 1..100) | `PopularList` |
| `/v1/series/recommendations/lists` | - | `[]RecommendationList` |
| `/v1/series/recommendations/{slug}` | - | `Recommendation` |
| `/v1/taxonomies/{type}` | `limit` (default 100, 1..200), `offset` (default 0) | `TaxonomyList` |
| `/v1/filters` | - | `FilterOptions` |
| `/v1/series/{id}` | - | `Series` (UUID or supported site URL) |
| `/v1/series/{id}/similar` | - | `SimilarSeries` |
| `/v1/series/{id}/reviews` | `cursor`, `limit` (default 10, 1..100) | `Reviews` |
| `/v1/series/{id}/chapters` | `cursor`, `limit` (default 24, 1..100), `sort_order`/`order` (asc/desc, default desc), `all` (`1,true,yes,on`) | `ChapterList` |
| `/v1/chapters/{id}` | - | `Chapter` with proxy image URLs |
| `/cdn-img/proxy/{hash}` | `If-None-Match`, `If-Modified-Since` | Streamed image bytes |

## Catalog parameters

Accepted keys: `q`, `type`, `status`, `format`, `subformat`/`subformats`, `genre`/`genres`, `theme`/`themes`, `author`/`authors`, `artist`/`artists`, `min_chapters`/`min`, `sort`, `sort_order`/`order`, `page`, `offset`, `limit`.

- Integer values must parse; 12 characters maximum; page clamped 1..10000, offset 0..1000000, limit 1..100 (default 24).
- `q` is trimmed and capped at 256 characters upstream.
- Multi-value keys accept repeated parameters and comma-separated values; empty values are dropped; duplicates are removed preserving order.

### Aliases

- type: `project`, `mirror`.
- status: `ongoing|berlangsung` -> ongoing, `completed|complete|tamat` -> completed, `hiatus`.
- format: `manhwa`, `manga`, `manhua`.
- sort: `latest|update|update-terbaru|recent` -> latest/desc; `new|new_manga|new-manga|seri-terbaru|newest` -> new_manga/desc; `popular|popularity|paling-populer|populer` -> popularity/desc; `rating|rating-tertinggi|top-rated` -> rating/desc; `az|a-z|title` -> title/asc; `za|z-a` -> title/desc.
- sort order override: `asc` or `desc` only.
- popular periods: `daily|harian|day`, `weekly|mingguan|week`, `alltime|all-time|all_time|all`.
- taxonomy types: `genre`, `theme`, `format`, `subformat`, `author`, `artist`.
- genre aliases: `josei` -> `josei-genre`, `bl` -> `boys-love`, `gl` -> `girls-love`.
- theme aliases: `cooking` -> `cooking-2`, `demons` -> `demons-2`, `harem` -> `harem-2`, `magic` -> `magic-2`, `regression` -> `regression-2`, `revenge` -> `revenge-2`, `system` -> `system-status-window`.
- subformat aliases: `adaptation`/`adaptasi` -> `adaptation-2`.
- `all`/`semua` clears single-value filters.

## Upstream contract

- Base `https://api.shinigami.io/v1`, site `https://s2.shinigami.mx` (the upstream moved from `s1.shinigami.mx`, which now redirects with HTTP 301 to `s2.shinigami.mx`), CDN `https://cdn.shinigami.gg` (all configurable).
- Headers: `Accept: application/json`, `Origin`/`Referer` from the site URL, configured user agent.
- Envelope `retcode` required; non-zero is an upstream failure. `meta.has_next`, `meta.next_cursor` (string or number).
- Endpoints used: `/manga/list`, `/manga/top`, `/manga/recommendation/lists`, `/manga/recommendation/lists/{slug}`, `/taxonomy/list`, `/manga/detail/{id}`, `/manga/{id}/similar`, `/manga/{id}/reviews`, `/chapter/{id}/list`, `/chapter/detail/{id}`.
- Identifier extraction accepts a UUID or an HTTPS URL on `s2.shinigami.mx`, `s1.shinigami.mx`, `shinigami.mx`, or `www.shinigami.mx` without query/fragment; rejects other schemes, hosts, and malformed IDs.
- Upstream bodies are bounded (4 MiB default). Timeouts, attempts, concurrency, and circuit breaker apply to every upstream request.
- Raw upstream payloads are never exposed; provider models are normalized into public DTOs.

## Image proxy

- Hash: 43 characters of Base64 URL alphabet, HMAC-SHA-256 over lowercase host + NUL + canonical path.
- Registry bounded by entries and TTL; previous HMAC keys accepted for rotation.
- Canonicalization: HTTPS only, no userinfo, allowlisted exact host, no query/fragment, absolute canonical path, no traversal, encoded separators, NUL, or backslashes, at least two path segments.
- Response: upstream content type (jpeg/png/webp/avif/gif only; SVG rejected), `Cache-Control: public, max-age=86400`, `X-Content-Type-Options: nosniff`, safe ETag/Last-Modified passthrough, Content-Length when within limit, streamed body with limit enforcement.
- 304 honors client validators. Unknown hash 404, malformed hash 400, invalid content type/oversize 502, upstream status 502.
- Redirects are never followed or forwarded. The CDN host is never exposed.

## Middleware behavior

- Request ID (`X-Request-ID`, 16 hex characters), structured JSON access log without secrets.
- Security headers: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Cross-Origin-Resource-Policy: same-site`.
- CORS only for configured exact origins, GET/OPTIONS, headers `Accept, Content-Type, X-Request-ID`, max-age 600; OPTIONS returns 204.
- Rate limit 60 requests/minute per resolved client IP with `X-RateLimit-Limit`, `-Remaining`, `-Reset`, 429 + `Retry-After`.
- Trusted proxy resolution: forwarding headers ignored unless the direct peer is in a configured CIDR. Precedence `CF-Connecting-IP`, `True-Client-IP`, `X-Real-IP`, `Forwarded`, `X-Forwarded-For`; chain walked from the nearest hop to the first untrusted address.
- Bounded inbound concurrency (256) and image concurrency (24), 503 `overloaded` with `Retry-After` when exhausted.
