# Legacy-to-Java Implementation Map

This table maps every legacy API route and frontend feature to the Spring Boot/Vaadin implementation.

## REST API (Go/Echo -> Java)

| Legacy Go handler | Java implementation | Notes |
| --- | --- | --- |
| `internal/httpserver/server.go` `/`, `/healthz`, `/readyz` | `api.RootMetadataFilter`, `api.MetaController` | Root negotiates JSON vs HTML; metadata body kept for JSON clients |
| `handleHome` | `api.CatalogController#home`, `application.CatalogService#home` | Same key `home:{limit}` and TTL |
| `handleSeriesList` | `api.CatalogController#series`, `CatalogService#list` | Same parameter aliases and cache key |
| `handleLatest`, `handleNewSeries` | `CatalogController#latest`, `#newSeries` | Defaults `latest` / `new_manga` |
| `handlePopular` | `CatalogController#popular`, `CatalogService#popular` | Period aliases, cursor, position assignment |
| `handleRecommendationLists`, `handleRecommendation` | `CatalogController#recommendationLists`, `#recommendation` | Slug normalization, fallback slug/name |
| `handleTaxonomies`, `handleFilters` | `CatalogController#taxonomies`, `#filters` | Bounded 3-way parallel taxonomy aggregation |
| `handleSeriesDetail`, `handleSimilar`, `handleReviews`, `handleChapters` | `SeriesController` | Same identifier extraction and chapter `all` loop (max 50 pages) |
| `handleChapter` | `ChapterController#chapter` | Image URLs rewritten through `ImageRegistry` |
| `handleImageProxy` | `ImageProxyController#proxy` | Streaming, conditional requests, safe headers, no redirects |
| `internal/config/config.go` | `config.ChaeProperties`, `application.yaml`, `.env.example` | Same environment variable names |
| `internal/cache/cache.go` | `infrastructure.cache.ResponseCache` | TTL, entry/byte bounds, request coalescing |
| `internal/images/*` | `infrastructure.images.*` | HMAC-SHA-256 registry, canonicalization, content type/limit validation |
| `internal/proxy/*` | `infrastructure.proxy.*` | `proxies.txt` formats, HTTP/HTTPS/SOCKS5, cooldown, no silent direct fallback |
| `internal/security/ip.go`, `ratelimit.go` | `infrastructure.security.ClientIpResolver`, `RateLimiter` | Trusted proxy CIDRs, header precedence, fixed-window limiter |
| `internal/upstream/shinigami/*` | `infrastructure.upstream.ShinigamiClient`, `Normalizer`, `UpstreamParams`, `JsonValues`, `CircuitBreaker` | Same aliases, clamp rules, raw mapping, retcode handling |
| `internal/httpserver/middleware.go`, `errors.go` | `api.RequestIdFilter`, `SecurityHeadersFilter`, `ChaeCorsFilter`, `RateLimitFilter`, `ConcurrencyFilter`, `AccessLogFilter`, `GlobalExceptionHandler`, `ApiFallbackController` | Same envelopes, status codes and error codes |
| `internal/observability/log.go` | Spring logging + `RequestIds` | 16-hex request IDs; access log `chae.access` |

## Frontend (Next.js -> Vaadin)

| Legacy Next.js source | Java/Vaadin implementation |
| --- | --- |
| `src/app/[locale]/layout.tsx`, `site-header`, `site-footer`, `mobile-nav`, `offline-banner`, `locale-switcher`, `theme-toggle` | `ui.MainLayout`, `ui.ChaeAppShell`, `ui.support.LocalePathFilter`, `ui.support.UiIndexHtmlListener`, `src/main/frontend/chae-bridge.js` |
| `src/state/preferences.ts`, `providers/preferences-provider.tsx`, `lib/theme-script.ts` | `ui.state.Preferences`, `ui.state.UiState`, `ui.support.BrowserStore`, `src/main/resources/META-INF/resources/chae/theme-init.js` |
| `src/db/library.ts`, `library-schema.ts`, `progress.ts`, `state/library.ts`, `lib/library/*` | `ui.state.LibraryRecord`, `LibraryChapter`, `ProgressRecord`, `LibraryExport`, `LibraryRefresher`, `UiState`, `ui.views.LibraryView` |
| `src/app/[locale]/(browse)/page.tsx`, `home-sections.tsx` | `ui.views.HomeView` |
| `search/page.tsx`, `catalog-filters.tsx`, `search-params.ts` | `ui.views.SearchView` |
| `popular/page.tsx`, `popular-browser.tsx` | `ui.views.PopularView` |
| `recommendations/page.tsx`, `recommendations/[slug]/page.tsx` | `ui.views.RecommendationsView`, `ui.views.RecommendationView` |
| `series/[id]/page.tsx`, `series-actions.tsx`, `save-to-library.tsx`, `chapter-list-panel.tsx` | `ui.views.SeriesView` |
| `settings/page.tsx`, `settings/*` | `ui.views.SettingsView` |
| `reader/[seriesId]/[chapterId]/page.tsx`, `reader/*`, `lib/reader/*` | `ui.views.ReaderView`, `src/main/frontend/chae-bridge.js` |
| `src/messages/*.json` | `src/main/resources/messages/*.json` (identical files), `ui.support.Messages`, `ui.support.ChaeI18nProvider` |
| `src/styles/globals.css` | `src/main/resources/META-INF/resources/chae/chae.css` |
| `src/components/states/*`, `not-found.tsx`, `error.tsx` | `ui.components.ErrorPanel`, `EmptyPanel`, `ui.views.NotFoundView`, `ui.MainLayout` |

## Intentional differences

1. **Locale-prefixed URLs**: legacy `/en-US/...` deep links redirect (302) to the canonical route and set the `NEXT_LOCALE` cookie; Vaadin routes are unprefixed.
2. **Root `/`**: the API metadata contract and the UI share the same path. Requests preferring HTML get the UI; JSON clients get the metadata document.
3. **Rate limiting scope**: the 60/minute JSON API quota applies to `/v1/**`, `/`, `/healthz`, `/readyz`; image proxy requests use a separate configurable limit (`IMAGE_RATE_LIMIT_REQUESTS`, default 1200/minute) because a single chapter can contain dozens of images. Both use the same trusted-proxy client identity and bounded limiter.
4. **Vaadin UI traffic** is not subject to the API request quota so page navigation and Vaadin internal requests do not consume external API budget.
5. **Client-side JS**: limited to browser storage, pre-paint theme, auto-scroll, pinch zoom, visible-page observation, image retry, and offline banner, as required for a Vaadin server-driven UI.
6. **Unknown UI routes**: the Vaadin not-found view is rendered and the initial document response carries HTTP 404 (`UiNotFoundStatusFilter`).

## Upstream domain update (2026-12-24)

- The upstream public site moved from `https://s1.shinigami.mx` to `https://s2.shinigami.mx` (`s1` responds with HTTP 301 to `s2`). `SHINIGAMI_SITE_URL` now defaults to `https://s2.shinigami.mx`, and `UpstreamParams` accepts `s2.shinigami.mx` in addition to the legacy hosts.
- The upstream API (`https://api.shinigami.io/v1`) and CDN (`https://cdn.shinigami.gg`) were unchanged and remain the configured defaults.
- `ProxyPool` rotates away from proxies that answer with 403/407/429 and cools them down (bounded by `UPSTREAM_ATTEMPTS`); direct mode does not retry an upstream 403.
