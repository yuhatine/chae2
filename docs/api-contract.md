# Chae API contract map

Source of truth: the implemented service in `/root/comic-api` (`internal/httpserver`,
`internal/domain`, `docs/openapi.yaml`, `README.md`). The frontend uses only the
routes and fields listed here.

## Origin and transport

- API base URL is configuration: server-side `API_BASE_URL` only (private or
  internal address). The browser never receives the API origin: JSON flows
  through Chae's same-origin `/api/comic/v1/*` proxy route, and images through
  the same-origin `/cdn-img/proxy/{hash}` image gateway.
- Success envelope: `{"ok": true, "data": ...}`.
- Error envelope: `{"ok": false, "requestId"?: string, "error": {"code": string, "message": string}}`.
- Rate limit: 60 requests per minute per resolved client IP, fixed one-minute
  window. `429` responses include `Retry-After`, `X-RateLimit-Limit`,
  `X-RateLimit-Remaining`, and `X-RateLimit-Reset`.
- Error codes observed in the implementation: `invalid_request`, `not_found`,
  `method_not_allowed`, `request_too_large`, `rate_limited`, `internal_error`,
  `request_failed`, `upstream_unavailable`, `overloaded`, `upstream_error`,
  `image_fetch_failed`, `image_too_large`, `invalid_image_content`,
  `invalid_image_reference`.
- CORS defaults are restrictive; the browser never calls the API cross-origin.
  JSON data goes through Chae's same-origin `/api/comic/v1/*` route handler.
- Image URLs returned by the API are relative paths of the form
  `/cdn-img/proxy/{hash}`. Chae serves that same path from its own origin and
  streams bytes from the configured API image proxy. Absolute URLs, CDN hosts,
  and any other path are rejected. The browser only requests Chae's origin for
  images; CDN hosts are never referenced.

## Endpoints

| Capability                | Request                                                        | Data shape                                                                              |
| ------------------------- | -------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| Service metadata          | `GET /`                                                        | `{apiVersion, status, requestId, routes}` (not used by Chae UI)                         |
| Home aggregation          | `GET /v1/home?limit=1..30`                                     | `Home`                                                                                  |
| Catalog / search          | `GET /v1/series`                                               | `SeriesList`                                                                            |
| Latest                    | `GET /v1/series/latest`                                        | `SeriesList`                                                                            |
| New series                | `GET /v1/series/new`                                           | `SeriesList`                                                                            |
| Popular                   | `GET /v1/series/popular?period=&cursor=&limit=`                | `PopularList`                                                                           |
| Recommendation lists      | `GET /v1/series/recommendations/lists`                         | `RecommendationList[]`                                                                  |
| Recommendation collection | `GET /v1/series/recommendations/{slug}`                        | `Recommendation`                                                                        |
| Taxonomies                | `GET /v1/taxonomies/{type}?limit=&offset=`                     | `TaxonomyList`                                                                          |
| Filter options            | `GET /v1/filters`                                              | `FilterOptions`                                                                         |
| Series detail             | `GET /v1/series/{id}`                                          | `Series`                                                                                |
| Similar series            | `GET /v1/series/{id}/similar`                                  | `{mangaId, count, items: Series[]}`                                                     |
| Reviews                   | `GET /v1/series/{id}/reviews?cursor=&limit=`                   | `{mangaId, pagination, items: Review[]}`                                                |
| Chapters                  | `GET /v1/series/{id}/chapters?cursor=&limit=&sort_order=&all=` | `ChapterList`                                                                           |
| Chapter detail            | `GET /v1/chapters/{id}`                                        | `Chapter`                                                                               |
| Image bytes               | `GET /cdn-img/proxy/{hash}`                                    | binary image + `Cache-Control: public, max-age=86400`, optional `ETag`, `Last-Modified` |

`{id}` accepts a UUID or a supported site URL. Chae always passes UUIDs returned
by the API.

### Catalog query parameters

`q`, `type` (`project|mirror`), `status` (`ongoing|completed|hiatus`), `format`
(`manhwa|manga|manhua`), `subformat`, `genre`, `theme`, `author`, `artist`
(comma-separated lists), `min_chapters` (1..100000), `sort`
(`latest|new_manga|popularity|rating|title`), `sort_order` (`asc|desc`), `page`
(1..10000) or `offset`, `limit` (1..100, default 24). The API also accepts
documented aliases; Chae sends canonical values only.

### Pagination

- Offset lists: `pagination {page, offset, limit, count, hasNext}`.
- Cursor lists (popular, reviews): `pagination {limit, count, hasNext, nextCursor?}`.
- Chapters: `{mangaId, sortOrder, count, hasNext, nextCursor?, truncated, items}`.
  `all=true` performs bounded all-page retrieval (up to 50 upstream pages).

### Domain fields used by Chae

- `Series`: `id`, `title`, `alternativeTitle?`, `url`, `format?`, `type?`,
  `country?`, `status?`, `releaseYear?`, `rating?`, `weightedScore?`,
  `ratingCount?`, `views?`, `bookmarks?`, `totalChapters?`, `latestChapter? {id, number?, url, releasedAt?}`,
  `cover?`, `coverPortrait?`, `badge?`, `description?`, `genres[]`, `themes[]`,
  `subformats[]`, `authors[]`, `artists[]` (`{id?, name, slug}`), `updatedAt?`, `position?`.
- `ChapterSummary`: `id`, `mangaId?`, `number?`, `title?`, `url`, `thumbnail?`, `views?`, `releasedAt?`.
- `Chapter`: `id`, `mangaId?`, `number?`, `title?`, `url`, `thumbnail?`, `views?`,
  `releasedAt?`, `pageCount`, `previous? {id, number?, url}`, `next? {id, number?, url}`,
  `images[] {page, url, lowResUrl?, width?, height?}`.
- `Review`: `id`, `mangaId?`, `score?`, `text`, `isSpoiler`, `author? {name?, username?, avatar?}`, `createdAt?`.
- `Home`: `hero[]`, `recommendations[]`, `popularDaily[]`, `projects[]`, `latestUpdates[]` (all `Series[]`).
- `PopularList`: `period`, `pagination`, `items[]`.
- `Recommendation`: `list {slug, name, description?, itemCount}`, `items[]`.
- `FilterOptions`: `types[]`, `statuses[]`, `formats[]`, `minChapters[]`,
  `sorts[{key,label}]`, `popularPeriods[]`, `genre[]`, `theme[]`, `format[]`, `subformat[]`.

## Verified implementation notes and limitations

- `latestChapter`, `chapters`, `reviews`, `similar` can be empty or omitted; the
  UI treats them as optional and renders honest empty states.
- The API exposes no accounts, ratings submission, comments, reading progress
  sync, or cross-device library. Chae keeps library and progress local.
- The API exposes low-resolution chapter page variants (`lowResUrl`) but no
  responsive cover variants; Chae never invents image query parameters.
- Chapter lists have no total count; Chae shows loaded counts and page progress
  from chapter page metadata, never fabricated totals.
- Covers can be absent or invalid and dropped by the API; Chae renders a
  typographic placeholder instead of a broken image.
- Metadata cache TTLs inside the API range from 45s to 300s; Chae also caches
  server-side fetch results briefly and avoids polling.
