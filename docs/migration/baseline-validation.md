# Baseline Validation

Recorded 2026-12-23 before any Java implementation.

## Legacy API (Go/Echo, `/root/comic-api` at `9803c19`)

Toolchain installed for verification: Go 1.27.5 (downloaded by the Go toolchain), Maven 3.8.7, OpenJDK 25.0.5.1.

| Command | Result |
| --- | --- |
| `go build ./...` | PASS |
| `go test ./...` | PASS (all packages: cache, config, httpserver, images, proxy, security, service, upstream/shinigami) |

## Legacy frontend (Next.js, `/root/chae` at `3548aac`)

Verified in the preceding stage on the same working tree:

| Command | Result |
| --- | --- |
| `npm run check` (Prettier, ESLint, tsc, Vitest, production build) | PASS, 73 unit tests in 15 files |
| `npx playwright test` | PASS, 61 browser tests (both styles, 5 viewports, locales, reader, library, data saver, visual regression) |

## Repository state

- Both working trees clean at the start; `proxies.txt` untracked and ignored in comic-api.
- Both remotes public on GitHub, no tags or releases.
- No GitHub Actions workflows exist in either repository.

## Environment constraints

- No Go toolchain was preinstalled; it was installed only to record the baseline and is not a target dependency.
- No Maven was preinstalled; Maven 3.8.7 was installed for the Java build.
- The WebFetch tool in this environment refuses arbitrary hosts, so official documentation pages could not be read directly; version compatibility is verified by resolving the exact artifacts from Maven Central and by compiling/running the application.
