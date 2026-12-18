# Stage 1 — Discovery, Library, Enhanced Reader, and Settings

Complete tasks in order. Preserve the architecture and design rules established in Stage 0. Read `AGENTS.md` and `DESIGN.md` before implementation.

## Task 1.1 — Discovery, Search, and Comic Detail Experiences

### Context

Chae is a comic discovery and reading client. Discovery screens must be useful, image-led, and consistent with the actual API capabilities.

### Goal

Build complete discovery and series-detail journeys using only supported API data.

### Requirements

- Implement the home/discovery page using the API's actual home aggregation and available sections.
- Implement catalog browsing, search, filters, sorting, and pagination only for parameters the API supports.
- Implement popular lists, recommendation collections, taxonomy/filter options, and latest/new sections where available.
- Implement a series detail page with cover, title, synopsis, metadata, tags, status, authors/artists, chapter list, similar series, and reviews only when supplied by the API.
- Provide clear loading, empty, no-results, partial-data, offline, and API error states.
- Use responsive editorial layouts with artwork as the focus. Avoid repetitive generic cards and excessive metadata clutter.
- Keep filters accessible and usable on mobile. Preserve filter state in URL query parameters when appropriate.
- Support locale-aware sorting labels and metadata formatting.
- Use stable pagination and deduplicate records across pages.
- Add appropriate metadata/SEO, canonical locale URLs, and descriptive page titles without exposing internal API details.
- Ensure save-to-library controls are accessible and have real persistence.

### Acceptance

- Discovery and detail flows work against mocked contract fixtures and, where configured, the real API.
- No unsupported filter or field is presented as working.
- Search, pagination, sorting, and filters behave predictably.
- Mobile and desktop layouts are verified.
- All visible strings are translated.

## Task 1.2 — Persistent Library and Automatic Update on Site Open

### Context

Users need a personal saved-comic library without creating an account on the anonymous API. Library state belongs to the browser/device unless an existing supported sync mechanism is explicitly discovered.

### Goal

Build a reliable local library and refresh saved comic metadata/latest chapter information whenever Chae is opened.

### Requirements

- Implement add/remove/save actions from discovery, series detail, and reader screens.
- Persist library records locally using an appropriate browser storage strategy (IndexedDB preferred for structured data; localStorage only for small preferences). Version the schema and handle migrations.
- Do not imply cross-device synchronization or server-side accounts when none exist.
- On each site/app opening, trigger one background refresh cycle for saved series, subject to a cooldown and visibility/network checks. Define “open” as a fresh app session or return after a configurable interval, not every render or route navigation.
- Fetch current series metadata and latest chapter information using actual API endpoints. If no latest-chapter field exists, derive it only from supported chapter-list data and document the method.
- Use bounded concurrency, request deduplication, per-item failure isolation, backoff, and cache-aware requests. Never fan out unbounded requests for a large library.
- Prioritize recently read or recently updated saved series. Do not block initial page rendering while refreshing.
- Store last successful update time, last known latest chapter, and update status. Show a discreet “new chapter” indicator and allow manual refresh.
- Handle quota errors, corrupted records, offline sessions, rate limits, and partial refresh failures without losing the existing library.
- Provide export/import of library data in a documented, versioned JSON format if feasible; validate imports and never execute imported content.
- Respect privacy: library data stays local unless the user explicitly configures another destination.

### Acceptance

- Saved comics survive reloads and browser restarts.
- A new app session triggers one bounded background update cycle.
- Repeated renders/navigation do not trigger duplicate refreshes.
- Failures never erase saved records or block reading.
- Refresh timestamps/status and new-chapter indicators are accurate and localized.
- Storage migration and import validation have tests.

## Task 1.3 — Enhanced Reader and Fast Image Delivery

### Context

The reader is the core experience. It must make chapter reading comfortable while conserving data and avoiding image-loading stalls.

### Goal

Build a polished reader with robust page navigation, image loading, and progress.

### Requirements

- Build a focused reader route using actual series/chapter identifiers and chapter-page metadata from the API.
- Support the reading layouts/directions that are appropriate to the source and user settings (for example, vertical scrolling and paged reading; right-to-left only if the app can implement it correctly).
- Provide chapter title/context, previous/next chapter navigation, page progress, page count when known, and a clear return-to-series action.
- Save reading progress locally per series/chapter, including last page and timestamp. Resume from the last position with a clear user experience.
- Load the first visible page with high priority. Lazy-load subsequent pages and keep a small configurable prefetch window. Cancel stale requests when changing chapter or leaving the reader.
- Use stable aspect ratios/dimensions from API metadata when available; otherwise use a neutral placeholder that avoids layout shift.
- Use bounded concurrent image loading. Add retry UI for failed pages and never launch an unbounded number of simultaneous requests.
- Respect API image proxy URLs and cache headers. Do not contact CDN/upstream hosts directly.
- Implement efficient image rendering, decoding, and memory cleanup. Avoid retaining every full-resolution image in application state.
- Offer an optional Data Saver mode: reduce prefetch, avoid speculative image loads, and use a lower-resolution API variant only if the API actually exposes one.
- Support keyboard controls with discoverable help and touch gestures that do not conflict with browser navigation or accessibility.
- Provide robust chapter transition behavior and handle deleted/unavailable pages gracefully.
- Add reader loading, offline, empty, and error states. Keep overlays minimal and dismissible.

### Acceptance

- Reader navigation and progress restoration work.
- First page prioritization and bounded prefetch are verified.
- Image failures can be retried without losing progress.
- No raw upstream/CDN URL is requested by the browser.
- Reader remains usable on narrow screens and with keyboard/screen reader.
- Data Saver measurably reduces speculative requests.

## Task 1.4 — Auto-Scroll, Optional Pinch Zoom, and Reader Preferences

### Context

Auto-scroll and pinch zoom are opt-in reader enhancements and must never make ordinary reading harder.

### Goal

Implement predictable, accessible reading controls with persisted preferences.

### Requirements

- Auto-scroll: provide start, pause, resume, stop, and a usable speed control. Use requestAnimationFrame or another appropriate mechanism with cleanup on route change, tab hiding, chapter end, and unmount.
- Auto-scroll must not steal focus, interfere with manual scrolling, or continue unexpectedly after the user interacts. Provide a clear pause/stop affordance.
- Persist auto-scroll speed and preferred state, but do not automatically start scrolling on page load unless the user explicitly enables that behavior.
- Pinch zoom must be disabled by default and enabled only through an explicit setting or reader control.
- When enabled, implement pinch gestures with sensible min/max scale, stable focal point, reset behavior, and a visible way to return to fit-to-width. Prevent accidental page zoom only within the reader surface and only while the feature is enabled.
- Preserve normal browser zoom and gestures outside the reader. Ensure keyboard alternatives for zoom and do not block assistive technology.
- Avoid applying transforms that cause text/image clipping, horizontal page overflow, or unexpected scroll jumps.
- Respect `prefers-reduced-motion`; transitions must remain subtle.
- Persist zoom preference and current session behavior appropriately without storing huge image state.
- Add tests for gesture state, cleanup, preference defaults, and interactions with manual scrolling.

### Acceptance

- Auto-scroll controls work and clean up all scheduled work.
- Speed changes are immediate and stable.
- Pinch zoom is off by default and works only after explicit opt-in.
- Normal browser gestures remain intact when pinch zoom is off.
- Keyboard and reduced-motion behavior are verified.

## Task 1.5 — Comprehensive Settings, Data Saver, and Final Quality

### Context

Settings should give users meaningful control without burying common actions or exposing technical jargon unnecessarily.

### Goal

Deliver a complete, coherent settings experience and production-quality finish.

### Requirements

- Create a settings area with clear navigation/grouping for:
  - Appearance: system/light/dark theme, reading surface, typography scale where relevant.
  - Language: English, Indonesian, Japanese, Spanish.
  - Reader: reading layout/direction when supported, page fit, page transition, auto-scroll speed, keyboard help, pinch zoom opt-in.
  - Images and data: Data Saver, prefetch amount, image loading behavior/quality only where supported, Wi-Fi-only prefetch if feasible, cache/storage usage and clear-cache action.
  - Library: background refresh enable/disable, refresh interval/cooldown, manual refresh, last refresh status, export/import/reset local library.
  - Accessibility: reduced motion preference respect, contrast/reading comfort options, focus/keyboard guidance.
  - Privacy and storage: explain local-only storage, show storage usage where available, clear local data with confirmation and clear scope.
- Group settings into concise sections with descriptions. Use accessible switches, selects, sliders, buttons, and confirmation dialogs. Avoid an overwhelming wall of controls.
- Persist preferences safely and version the settings schema. Defaults must be conservative for data usage and accessibility.
- Make Data Saver a first-class toggle available from reader/settings. It should reduce prefetch and background image work, not merely change a label.
- Add a visible but discreet offline/network state where useful. Avoid constant polling.
- Ensure all routes and settings are fully localized in all four locales.
- Add tests for preference persistence, settings migrations, data-saver request policy, library refresh scheduling, and reader state.
- Run production checks, browser tests, accessibility checks, and performance profiling on representative mobile and desktop viewports.
- Review bundle size, image network behavior, API request count, cache policy, and layout shifts.
- Finish README with setup, environment variables, API contract configuration, i18n, storage/privacy model, data-saving behavior, tests, and deployment.
- Review the UI against `DESIGN.md` and remove generic AI-looking patterns, unnecessary icons, gratuitous animation, blue/purple default accents, dead controls, and untranslated strings.

### Acceptance

- All settings work and persist across reloads.
- Data Saver changes actual request/prefetch behavior.
- Library refresh controls and local-data actions work safely.
- All four locales are complete.
- Accessibility, responsive behavior, and performance checks have actual evidence.
- Production build and all relevant tests pass.
- README accurately describes implemented behavior and limitations.

---

## Stage 1 Exit Gate

Before declaring completion:

1. Run formatting, lint, strict typecheck, unit/component tests, and production build.
2. Run available browser tests at mobile, tablet, and desktop sizes.
3. Verify locale redirects and explicit locale persistence.
4. Verify library refresh is bounded and does not happen on every render.
5. Inspect network requests to confirm image and API traffic use only the configured API origin.
6. Verify Data Saver reduces speculative requests and pinch zoom remains opt-in.
7. Test keyboard navigation, screen-reader labels, contrast, and reduced motion.
8. Review the entire UI for anti-slop compliance using `DESIGN.md`.
9. Report exact commands/results, features completed, known API limitations, performance observations, and remaining risks. Do not claim checks that were not run.
