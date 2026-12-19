# Verification log

Commands run in this repository, with observed results. Screenshots and dist
folders are gitignored; everything below is reproducible from the checked-in
source, fixtures, and tests.

## Stage 1 baseline

- `npm run typecheck`, `npm run lint`, `npm run test` (61 tests at the time),
  `npm run build`, and `npm run check` passed.
- Playwright covered locale negotiation, discovery/search/pagination, series
  detail, library refresh cooldown and import/export, reader progress/resume,
  keyboard navigation, auto-scroll, opt-in pinch zoom, Data Saver request counts,
  responsive widths, contrast, focus, reduced motion, and theme persistence.
- Live API integration was exercised against the local comic API; images were
  verified through the app's same-origin image gateway.

## Stage 2 verification

- `npm run format:check`: passed.
- `npm run lint`: passed (0 errors, 0 warnings).
- `npm run typecheck`: passed (strict TypeScript).
- `npm run test`: 73 unit/component tests passed across 15 files.
- `npm run build`: passed.
- `npm run build:visual`: passed; isolated `.next-visual` build used by the
  fixture-backed visual regression server.
- Full Playwright suite: **61 passed, 0 failed**.
  - Both visual styles at 360x800, 430x930, 768x1024, 1366x768 and 1600x1000 on
    home, search, series, reader, library, and settings with no horizontal
    overflow.
  - Locale negotiation and persistence; Japanese, Indonesian, and Spanish render
    without overflow.
  - Monochrome is the default for new installations; visual style switches live
    without reload, persists across reloads, applies before paint, and
    propagates to an open reader tab through the storage listener. Neobrutalism
    renders as a distinct complete style; the legacy `brutal` and `classic`
    values migrate to the two final styles.
  - Dialogs, mobile navigation, not-found pages, skeletons, and state panels use
    the selected style.
  - Contrast verified for both styles in light and dark for body, muted, accent,
    and primary control pairs.
  - Data Saver: in paged reading, speculative image requests drop from two pages
    to one, and the preference persists.
  - Visual regression: 18 deterministic snapshots (both styles; home, settings,
    series, reader, reader controls, library, dark home) using Playwright
    `toHaveScreenshot` and a fixture API server so live upstream changes cannot
    break baselines.
- Visual review screenshots: `artifacts/stage2-before/`,
  `artifacts/stage2-after-monochrome/`, `artifacts/stage2-after-neobrutalism/`.

## Network and privacy checks

- Browser traffic stays on the app origin: `/api/comic/v1/*` for JSON and
  `/cdn-img/proxy/{hash}` for images. The app server forwards to `API_BASE_URL`.
- The JSON proxy only accepts documented routes and whitelisted query parameters.
- The image gateway only accepts 43-character URL-safe hashes and forwards safe
  cache headers. No CDN hostname appears in UI strings, errors, or image URLs.

## Known limitations

- Visual regression baselines are captured on the Linux Chromium build in this
  environment; other platforms may need regenerated snapshots.
- The fixture API and isolated `.next-visual` dist are test-only.
- Library refresh state is shared through localStorage but settings propagation
  is live while library records are not synchronised live between tabs.
- The API may return identical high- and low-resolution page URLs; Data Saver
  then saves prefetch and concurrency, not image bytes.
