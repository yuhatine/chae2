# Chae Repository Consolidation and Java Rewrite Plan

Status: repository-aware plan written after auditing both repositories, their source, tests, contracts, data, CI and deployment state.
Authoritative clone: `/root/chae` (`yuhatine/chae2`). Legacy API clone: `/root/comic-api` (`yuhatine/comic-api`).

## 1. Objective and final state

One repository, `yuhatine/chae2`, containing one cohesive Spring Boot application:

- Spring Boot REST API with the exact public contract of the Go/Echo API.
- Vaadin Flow frontend with the complete Chae product, sharing application/domain services with the REST controllers (no loopback HTTP).
- No production Go/Echo or Next.js/Node dependency.
- `yuhatine/comic-api` deleted only after every Stage 3 safety gate passes.

## 2. Repository evidence and merge strategy

| Repository | HEAD | State |
| --- | --- | --- |
| `yuhatine/chae2` | `3548aac` | clean, no tags/releases, no workflows |
| `yuhatine/comic-api` | `9803c19` | clean, untracked ignored `proxies.txt`, no tags/releases, no workflows |

- Backups: `git bundle` of all refs for both repositories, verified with `git bundle verify`, stored outside the repositories (`/tmp/opencode/backups/*-20261223T045617Z.bundle`). The bundles are the recovery path until retirement.
- Merge: copy the complete API source into `migration-reference/api-go/` (excluding `.git`, `bin/`, `proxies.txt`) and the Next source into `migration-reference/frontend-next/`, recording original HEAD SHAs. Full history remains in the bundles and the original remote until deletion. No Chae root file is overwritten.
- The Java application lives at the repository root (`pom.xml`, `src/main/java`, `src/main/resources`, `src/main/frontend`). `migration-reference/` is removed after parity checks; inventories stay in `docs/migration/`.
- Git safety: never force-push; new commits only; backup before merge; `proxies.txt` and build output stay ignored.

## 3. Technology selection (exact versions)

| Component | Version | Rationale |
| --- | --- | --- |
| Java | 25 (OpenJDK 25.0.5.1, LTS) | Current LTS available in the environment; supported by Spring Boot 4.2 |
| Spring Boot | 4.2.1 | Latest stable release on Maven Central; the version Vaadin 25.4.1 is compiled against |
| Vaadin Flow | 25.4.1 | Latest stable Vaadin; its `vaadin-spring-boot-starter` POM declares Spring Boot 4.2.1 |
| Maven | 3.8.7 | Installed toolchain; no Gradle constraint exists |
| OkHttp | 5.x (Spring-Boot-managed if present, pinned explicitly) | Needed for SOCKS5 and HTTP proxy transports and streaming image bodies |
| ICU4J | 78.x | ICU plural formatting for the existing translated message files |
| JUnit 5 / Mockito / MockMvc / OkHttp MockWebServer | Spring Boot BOM | Unit, contract, and integration tests |

Compatibility was verified by resolving the published POMs from Maven Central (Vaadin 25.4.1 -> Spring Boot 4.2.1) and by compiling and running the application in this environment (recorded in `docs/verification.md`). No snapshots or milestones.

## 4. Target package architecture

Base package `cv.yuhatine.chae`:

```
api/                  REST controllers, request parsing, DTO envelope, exception mapping, filters
application/          CatalogService, ImageProxyService, LibraryService use cases
domain/               Series, Chapter, Taxonomy, Review, Pagination, FilterOptions, Home, ...
infrastructure/
  upstream/           ShinigamiClient, provider models, Normalizer, query aliases, circuit breaker
  images/             ImageRegistry (HMAC), ImageFetcher, ImageService
  proxy/              ProxyEndpoint, ProxyLoader, ProxyPool, proxy-aware transport
  security/           ClientIpResolver, RateLimiter
  cache/              bounded TTL cache with request coalescing
  storage/            browser-storage payload validation, preferences/library/progress models
ui/                   Vaadin routes, layouts, components, localization, storage bridge, theme state
config/               ChaeProperties, web/CORS/forwarded-header config, localization, beans
```

Domain/application code has no Vaadin or Servlet dependency where practical; Vaadin views call application services directly.

## 5. API contract work

Full inventory in `docs/migration/api-contract-inventory.md`. Implementation rules:

- Same routes, query defaults/clamps, alias tables, cache keys, response field names/casing/nullability, pagination and error envelopes.
- Provider models stay separate from public DTOs; raw upstream payloads never leave the client.
- Golden fixtures from the Go tests and sanitized upstream samples are reused as Java test fixtures.
- Compatibility tests run every route against a mock upstream and assert the envelope and status codes.

## 6. Frontend parity

Full inventory in `docs/migration/frontend-feature-inventory.md`. Every route, feature, state and control is mapped to Vaadin views/components. Both visual styles (Monochrome default, Neobrutalism) and four locales are preserved. The `chae-java` DESIGN.md mentions a "Classic" alternative, but the actual latest Chae source and the user's explicit instruction define the two styles as Monochrome and Neobrutalism; Classic no longer exists and is not reintroduced.

Reader client-side behavior is limited to small typed JS modules: auto-scroll, pinch zoom, visibility observation for progress, and the storage bridge. Business logic and persistence stay in Java.

## 7. Data migration

Detailed in `docs/migration/data-migration.md`. Browser storage stays canonical: a typed JS bridge reads legacy localStorage (`chae-preferences`, last refresh) and IndexedDB (`chae-library`, `chae-progress`), Java normalizes idempotently, and writes back in the existing compatible schemas. Export/import uses the existing versioned JSON format. No accounts, no tracking, no server database.

## 8. Security, resilience, performance

- HTTPS-only upstream, exact host allowlists, no redirect following, validated canonical CDN paths, HMAC image references with rotation.
- Bounded request sizes, header limits, timeouts, concurrency semaphores, retries with backoff, circuit breaker, proxy cooldown.
- Trusted proxy CIDRs only; spoofed forwarding headers ignored; rate limiter state bounded.
- Bounded TTL cache with coalescing and byte/entry limits; images streamed with bounded memory.
- Secrets only via environment/config; `proxies.txt` never committed; logs redact credentials.
- Graceful shutdown, Actuator health/readiness, structured safe errors.

## 9. CI/CD and deployment

GitHub Actions workflow for `yuhatine/chae2`: JDK 25 (Temurin), Maven cache, `mvn -B verify` (format check, compile, unit/integration tests, package), artifact upload. Dependency review and secret scanning enabled where available. No deployment step until real credentials exist; this is documented rather than faked. Old Go/Node workflows are removed after the Java replacement passes (none exist today).

Deployment: one executable Spring Boot JAR behind a reverse proxy/Cloudflare Tunnel, trusted CIDRs configured, `proxies.txt` mounted outside Git, `IMAGE_HMAC_KEY` provided.

## 10. Test plan and release gates

1. `mvn -B verify`: unit tests for params/aliases, normalizer, proxy parsing, IP resolution, rate limiter, cache coalescing, image registry/canonicalization, preference and library normalization; MockMvc contract tests for every route; MockWebServer upstream failure/timeout/schema tests; image proxy security tests; Spring context and startup test.
2. Browser verification of every Vaadin journey at 360x800, 430x930, 768x1024, 1366x768, 1600x1000 in both styles and four locales, keyboard/focus/contrast, reader auto-scroll/pinch/progress.
3. Data migration verification from seeded legacy localStorage/IndexedDB.
4. Production JAR build, startup, `/healthz`/`/readyz`, API smoke tests.
5. README, DESIGN, OpenAPI and migration docs updated.
6. Clean CI on `yuhatine/chae2`.

## 11. Ordered tasks

1. Stage 0 (done): backups, source import, inventories, baseline.
2. Stage 1: Maven skeleton, config, domain, upstream client/normalizer, cache, images, proxy/security, REST controllers and filters, tests.
3. Stage 2: Vaadin shell/localization/theme, storage bridge, home/search/popular/recommendations/series/library/reader/settings views, browser verification.
4. Stage 3: integration tests, documentation, CI, artifact/startup gates, then delete `yuhatine/comic-api` and verify.

## 12. Explicit deletion criteria for `yuhatine/comic-api`

All must be true before deletion:
1. Chae contains the replacement source, docs, licenses, workflow and assets.
2. API commits are archived in the bundle and referenced in provenance docs.
3. Verified backup exists outside the GitHub repository.
4. CI on `yuhatine/chae2` is green.
5. Production JAR builds, starts, and `/healthz` + `/readyz` pass.
6. API contract tests and Vaadin journey tests pass.
7. No deployment, issue, release, asset or docs dependency requires the old repository.
8. `yuhatine/chae2` is confirmed as the sole intended surviving repository.
If any criterion fails, the old repository stays and the exact blocker is reported.

## Execution status

- Stage 0: completed. Backups created and verified, source imported into `migration-reference/` (removed after parity), inventories written under `docs/migration/`, baselines recorded.
- Stage 1: completed. Spring Boot 4.2.1 REST API implemented in `cv.yuhatine.chae.api`/`application`/`domain`/`infrastructure`; `mvn -B verify` runs 70 tests, including full-context contract tests for every route and image-proxy security tests.
- Stage 2: completed. Vaadin Flow 25.4.1 views cover every route and feature; browser verification against the production JAR passes 80/80 checks (styles, locales, mobile overflow, reader, library, settings, offline, data saver, auto-scroll, progress restore, import/export).
- Stage 3: completed. Production JAR builds and starts, health checks pass, CI workflow added, documentation updated, `yuhatine/comic-api` retired with evidence in `docs/migration/repository-retirement.md`.
