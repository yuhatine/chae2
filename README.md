# Chae

Chae is a calm, editorial web client for a comic REST API. It covers discovery,
search and filters, series detail, a local library, an enhanced reader, and
complete reading and data-use settings. It has no accounts and no server-side
user profiles: library, progress, and preferences stay in the browser.

Live site: https://chae.yuhatine.cv  
Backend: https://github.com/yuhatine/comic-api

## Stack

- Next.js 16.5 (App Router), React 19, TypeScript strict.
- Tailwind CSS 4 and shadcn-style Radix primitives as the component foundation.
- Chakra UI 3 for the accessible range slider primitive only, mounted with
  preflight disabled so it cannot conflict with the Tailwind base layer.
- Motion is installed for restrained transitions; the current UI relies on CSS
  transitions only where they clarify state, and respects reduced motion.
- Zustand for preferences, library, and reader session state.
- next-intl 4 for locale routing and messages.
- Zod for API boundary validation.
- idb for IndexedDB library and progress storage.

## Getting started

```sh
npm install
cp .env.example .env
npm run dev
```

The app runs at `http://localhost:3000`. The API defaults to
`http://127.0.0.1:8080`. Start the comic API (see its README) before the web
client.

### Environment

| Variable       | Default                 | Meaning                                                                               |
| -------------- | ----------------------- | ------------------------------------------------------------------------------------- |
| `API_BASE_URL` | `http://127.0.0.1:8080` | Server-side comic API origin. May be a private address. Never exposed to the browser. |

The browser never talks to the API origin directly. JSON requests go through
Chae's same-origin `/api/comic/v1/*` route handler, and images go through the
same-origin `/cdn-img/proxy/{hash}` gateway. This avoids exposing an internal
API host, bypasses browser CORS/CORP constraints, and means every outbound
request is made by the Next.js server to the configured API.

The gateway forwards only known API paths and query parameters. It refuses
unknown routes, invalid UUIDs, arbitrary URLs, and oversized query strings.

## Localization

Routes are always locale-prefixed: `/en-US`, `/id-ID`, `/ja-JP`, `/es-ES`.
Root `/` negotiates from the browser's `Accept-Language` and redirects; English
is the fallback. next-intl stores the last explicit locale in the `NEXT_LOCALE`
cookie, which takes precedence on later visits. `<html lang>` and dates/numbers
follow the active locale. All four dictionaries are complete and tested for key
parity, hidden English strings, em dashes, and emoji.

## API contract

The typed client mirrors the implemented comic API (see `docs/api-contract.md`
for the full map): home, catalog/search, latest, new, popular, recommendation
collections, taxonomies, filters, series detail, similar series, reviews,
chapters, chapter detail, and the image proxy. Responses are validated with Zod
before rendering. API error envelopes are normalized into offline, rate-limited,
not-found, invalid, upstream, overloaded, and server categories. No upstream
message, CDN host, or internal URL reaches the UI.

Server-side fetches use the API's own cache windows and Next's data cache; the
same-origin client proxy uses short revalidation windows per endpoint. The app
never polls. The library refresh is the only background request cycle.

## Library

Saved comics live in IndexedDB (schema v1) with a bounded metadata record:
title, cover proxy path, format, status, latest chapter, total chapters, timestamps,
and last refresh error. Corrupt records are skipped on read instead of breaking
the library. Exports use a versioned JSON file (`version: 1`, `product: "chae"`)
and imports are validated before replacing local records; invalid files are
rejected without touching saved data.

On a new app session, Chae runs one background refresh cycle for saved comics:
bounded concurrency (2), at most 24 series per cycle, a configurable cooldown
(default 60 minutes), per-item failure isolation, and a stop on API rate limits.
Failures never delete saved records. Manual refresh bypasses the cooldown but
remains bounded. A new-chapter badge appears when the latest chapter ID changes
and is cleared when the user opens the series or the matching chapter.

## Reader

- Vertical continuous reading (default) and paged reading with LTR/RTL.
- Fit width or fit height in paged mode.
- Reading progress per chapter in IndexedDB, with a resume banner that prefers
  the saved page without overwriting it until the user chooses.
- Bounded image loading: only activated pages receive a `src`, at most three
  concurrent loads in normal mode, one in Data Saver mode.
- First visible page is prioritized with `fetchpriority="high"`.
- Prefetch is bounded to 0-3 pages and disabled by Data Saver.
- Data Saver also uses the API-provided low-resolution page variant when the
  API supplies a distinct one.
- Page failures show a retry action; progress is preserved.
- Auto-scroll uses requestAnimationFrame, stops at the chapter end, pauses on
  manual scrolling or tab hiding, never starts on its own, and cleans up on
  unmount. Speed is persisted.
- Pinch zoom is off by default. When enabled it works with two pointers inside
  the reader surface only, with keyboard alternatives (`+`, `-`, `0`). With it
  disabled, no touch handlers are attached.
- Keyboard navigation works in paged mode (arrows, Page Up/Down, Home/End) and
  shortcuts are documented in a dialog.

## Data and privacy

Settings, library, and reading progress are local to the browser. There is no
account, sync, analytics, or third-party script. Data Saver, prefetch limits, and
bounded image loading keep network usage predictable. The clear-data action asks
for confirmation and removes preferences, library, progress, and refresh
metadata. Language selection remains in the locale cookie unless the cookie is
cleared separately.

## Visual styles

Chae ships two complete black-and-white visual styles. New installations start
with **Monochrome**: quiet white and black surfaces, fine rules, restrained
editorial headings, and underlined active navigation. **Neobrutalism** is the
louder variant: square geometry, heavy outlines, weight-800 display type,
inverted active states, and a hard offset shadow limited to dialogs and the
featured cover. The previous warm Classic style has been removed.

Switch styles in Settings > Appearance > Visual style. The choice applies
immediately without a reload, persists in `chae-preferences` (schema version 3),
propagates to other open tabs, and is applied by an inline head script before
paint so there is no flash of the wrong style. Older saved preferences migrate
automatically (`brutal` to Neobrutalism, `classic` to Monochrome) without
touching theme, reader, or data settings. Theme (system/light/dark), reading
surface, contrast, and text scale remain independent and work in both styles.
Both styles are fully translated and cover every route, dialog, menu, reader
control, skeleton, and state. `DESIGN.md` documents the token tables and
component rules.

## Design direction

Reading this as: an editorial comic discovery and reading client for long-session
readers. Dials: ENERGY 2, RHYTHM 2, MOTION 1. Monochrome uses one typographic
voice, fine rules, and understated active states. Neobrutalism amplifies the same
structure with heavier rules, bolder type, and hard offset shadows.

- Both styles are strictly monochrome; they differ in weight, rules, geometry,
  and state treatment, not in hue.
- Typography: system UI sans with Japanese fallbacks. Both styles avoid webfont
  downloads; Neobrutalism uses heavier display weight, Monochrome a quieter one.
- Covers are the focus: consistent 2:3 frames, explicit dimensions, and a
  typographic fallback when a cover is missing.
- Dividers, whitespace, and a few surface changes replace stacked cards and
  shadows. The wordmark period is the identity motif.
- Motion is limited to short hover/focus and dialog transitions and is disabled
  under reduced motion.

## Scripts

```sh
npm run dev          # development server
npm run build        # production build
npm run start        # production server
npm run lint         # ESLint
npm run typecheck    # strict TypeScript
npm run test         # Vitest unit/component tests
npm run format       # Prettier write
npm run format:check # Prettier check
npm run check        # format, lint, typecheck, tests, build
npm run test:e2e     # Playwright browser tests (API and app must be running)
npm run build:visual # build the isolated dist used by visual regression tests
```

Playwright tests cover locale negotiation and persistence, discovery, search and
filters, pagination, series detail, saving, the library refresh cycle and
cooldown, import/export validation, offline behavior, reader progress and resume,
paged keyboard navigation, auto-scroll, opt-in pinch zoom, Data Saver request
counts, responsive layouts at five widths in both visual styles, contrast for
both styles in light and dark, focus visibility, style switching (including across
tabs while a reader is open), and image requests staying on Chae's image gateway.

Visual regression snapshots use deterministic API fixtures served by
`scripts/fixture-server.mjs` and an isolated `next start` instance built with
`npm run build:visual` (dist `.next-visual`), so screenshots never depend on live
upstream data. Baselines live in `e2e/visual.spec.ts-snapshots/`.

## Known limitations

- The API has no accounts, cross-device sync, comments, or reading-progress
  endpoint; all personal data is local.
- The API returns no responsive cover variants. Covers use one size.
- Multi-tab library updates are not synchronized through BroadcastChannel; the
  refresh cooldown is shared through localStorage, but two tabs can each run one
  cycle when opened at the same moment.
- Browser HTTP caching is managed by the browser; the settings page explains
  local usage but does not attempt to purge browser caches.
- Auto-scroll is available in vertical layout only.
- The API may return identical high and low resolution page URLs; Data Saver
  then saves prefetch and concurrency, not image bytes.
- Visual regression baselines are captured on the same Linux Chromium build used
  here; other platforms may need regenerated snapshots.

## License

MIT. See [LICENSE](LICENSE).
