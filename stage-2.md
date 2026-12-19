# Stage 2 — Complete Visual Redesign: Monochrome Brutalism

The current Chae UI feels too basic and dated. This stage is a product-wide redesign, not a small theme adjustment.

**Primary direction: Monochrome Brutalism.** Make Chae bold, deliberate, contemporary, editorial, and highly usable. Users must be able to switch the visual style in Settings.

Do not rebuild the application from scratch or discard working features. Inspect the current implementation, then redesign the entire visual system and every user-facing surface while preserving behavior, API integration, user data, and accessibility.

## Task 2.1 — Audit the Existing Product

### Context

Chae has been implemented through Stage 0 and Stage 1. The visual quality now needs a substantial upgrade.

### Goal

Establish a repository-aware redesign plan before modifying components.

### Requirements

- Inspect every route and state: discovery, search, series detail, library, reader, settings, dialogs, menus, loading, empty, error, offline, and not-found states.
- Use installed browser/visual-testing tools and relevant harness skills to inspect screenshots at phone, tablet, laptop, and wide-desktop sizes.
- Read `DESIGN.md`, `AGENTS.md`, `PLAN.md`, and previous stage requirements.
- Identify outdated component defaults, weak hierarchy, excessive cards/containers, inconsistent spacing, unnecessary icons, poor density, and unclear interactions.
- Map all surfaces that require redesign. Do not focus only on the home page.
- Write a concise implementation checklist before changing the UI.
- Preserve API contracts, locale routing, library data, reading progress, settings, and all working functionality.

### Acceptance

- The redesign scope covers the whole product.
- Current UI weaknesses and planned changes are documented.
- No user data or functional feature is discarded.
- The plan is based on actual browser inspection.

## Task 2.2 — Build the Monochrome Brutalism Design System

### Context

Monochrome Brutalism is the new primary visual direction. It should feel strong and editorial while remaining polished, readable, and comfortable for long reading sessions.

### Goal

Create one cohesive reusable design system.

### Requirements

- Use a strict monochrome palette: black, white, and a controlled range of neutral grays. Avoid colorful accents, blue/indigo/purple, gradients, glass effects, and ornamental color.
- Use strong contrast, deliberate typography, clear grid structure, bold alignment, and intentional whitespace.
- Prefer square or minimally rounded geometry, crisp rectangular surfaces, strong outlines, and deliberate dividers over soft rounded cards.
- Use hard/offset shadows sparingly and consistently. Do not put every element in a bordered box.
- Create an editorial type system with expressive headings, clear labels, readable body text, and compact but legible metadata. Ensure glyph coverage and line-height for English, Indonesian, Japanese, and Spanish.
- Use asymmetry only when it improves hierarchy. Avoid chaotic or arbitrary brutalism.
- Keep comic covers and chapter artwork prominent; visual styling must not compete with the artwork.
- Define semantic tokens for backgrounds, foregrounds, muted text, borders, focus, surfaces, buttons, inputs, overlays, and reader controls.
- Define consistent variants for buttons, inputs, tabs, menus, dialogs, navigation, lists, content grids, chapter rows, notices, and skeletons.
- Keep shadcn/ui and Tailwind as the primary implementation foundation. Motion must remain purposeful. Chakra UI, if used, must share the same semantic tokens and must not create a second design language.
- No emoji. No scattered icons. Prefer typography and explicit labels; use a consistent icon family only where symbols materially improve recognition.
- Design focus, hover, active, selected, disabled, loading, and destructive states.
- Ensure the system works across all locales and responsive sizes.

### Acceptance

- A documented token system and reusable component variants exist.
- Monochrome Brutalism is coherent across the app.
- Typography, contrast, spacing, borders, and geometry are consistent.
- The style is bold without becoming chaotic, illegible, or inaccessible.

## Task 2.3 — Add a Visual Style Switch in Settings

### Context

Users must be able to choose the visual style. Monochrome Brutalism is the new default, but users can switch to the existing/standard style.

### Goal

Implement a persistent, accessible appearance-style preference.

### Requirements

- Add a clearly named **Visual Style** setting in Appearance.
- Provide at least two complete options:
  1. **Monochrome Brutalism** — the new high-contrast monochrome design.
  2. **Classic** — a refined version of the previous/standard Chae style, with its own coherent tokens and component treatments.
- Monochrome Brutalism is the default for new installations.
- Preserve system/light/dark theme preferences if supported. Define their relationship to Visual Style clearly; avoid confusing or contradictory controls.
- Both styles must be complete. Classic must not be a broken or partially styled fallback.
- Persist the selected style using the existing settings mechanism.
- Apply changes without a full reload and prevent a flash of the wrong style or hydration mismatch.
- Apply the selected style to every route, dialog, menu, reader control, skeleton, error state, and mobile navigation.
- Localize setting labels and descriptions in English, Indonesian, Japanese, and Spanish.
- Support keyboard and screen readers. Do not indicate selection through color alone.
- Migrate existing appearance preferences safely without overwriting unrelated settings.

### Acceptance

- Monochrome Brutalism is the default for new users.
- Users can switch between both styles in Settings.
- The preference persists across reloads and navigation.
- Switching causes no broken layouts, hydration warnings, or unstyled flash.
- Both styles work across all routes and locales.

## Task 2.4 — Redesign Every Chae Surface

### Context

A design system is only successful when applied consistently. All user-facing surfaces and edge states must be redesigned.

### Goal

Bring the entire product into alignment with the new visual direction.

### Requirements

Redesign and verify all applicable areas:

- **Global shell:** header, desktop/mobile navigation, search, locale selector, theme controls, settings entry, footer, overlays.
- **Discovery:** home sections, featured content, latest updates, popular lists, recommendations, taxonomy/filter controls, search results, sorting, pagination, no-results states.
- **Series detail:** cover composition, title/synopsis hierarchy, metadata, tags, save action, chapter list, similar series, reviews.
- **Library:** saved comics, update indicators, reading progress, sorting/filtering, manual refresh, empty state, local-data actions.
- **Reader:** focused reading surface, chapter toolbar, page progress, page images, loading/retry states, chapter navigation, auto-scroll and pinch-zoom controls, reading-position restoration.
- **Settings:** section navigation, appearance/style selector, language, reader preferences, images/data, library refresh, accessibility, privacy, storage, import/export, destructive confirmations.
- **System states:** skeletons, empty states, errors, offline indicators, rate-limit feedback, dialogs, sheets, toasts, tooltips, menus, not-found pages.

Design guidance:

- Use editorial composition and intentional information density. Do not simply put every section inside a rounded card.
- Make primary actions obvious through hierarchy and placement, not excessive color or icons.
- Keep cover ratios consistent and prevent layout shift.
- Keep mobile navigation and reader controls compact and thumb-reachable.
- Keep the reader calm and distraction-free even when the rest of the product is visually bold.
- Never sacrifice readability for the brutalist aesthetic.
- Avoid excessive animation. Respect `prefers-reduced-motion`.
- Keep all copy localized. Do not introduce fake content or dead controls.

### Acceptance

- All routes and states use the selected visual style.
- No major page retains the old default component styling.
- Desktop and mobile layouts are intentionally designed, not mechanically rescaled.
- Reader comfort and comic artwork remain priorities.
- All existing interactions and features continue to work.

## Task 2.5 — Responsive, Accessibility, and Visual Regression Verification

### Context

A full redesign can introduce regressions in layout, interaction, readability, and accessibility.

### Goal

Verify the redesign systematically before shipping.

### Requirements

- Use installed browser automation and visual-testing skills/tools to inspect both styles at:
  - Small phone: approximately 360 × 800.
  - Large phone: approximately 430 × 930.
  - Tablet: approximately 768 × 1024.
  - Laptop: approximately 1366 × 768.
  - Wide desktop: approximately 1600 × 1000.
- Verify every locale, especially Japanese line-height/glyph coverage and longer Spanish/Indonesian labels.
- Test switching styles on multiple routes and while the reader is open.
- Test system/light/dark interactions if those preferences remain supported.
- Verify keyboard navigation, visible focus, screen-reader labels, contrast, browser zoom, touch targets, and reduced motion.
- Verify dialogs, menus, reader gestures, auto-scroll, pinch zoom, library refresh, and image loading still work.
- Check horizontal overflow, clipped text, layout shifts, unreadable metadata, hidden controls, and sticky elements obstructing content.
- Run formatting, lint, strict TypeScript checks, unit/component tests, and production build.
- Use visual regression screenshots where available; compare both styles and fix inconsistencies.
- Check bundle size and runtime performance. Do not add large dependencies just for styling.
- Update `DESIGN.md` to document final tokens, style variants, and component guidance.
- Update README or project docs to explain the Visual Style setting and both styles.

### Acceptance

- Both visual styles pass responsive checks.
- No major accessibility regression is introduced.
- Existing product features still pass their tests.
- Production build and relevant quality checks pass.
- `DESIGN.md` accurately describes the implemented system.
- Report actual commands, test results, browser checks, and remaining limitations. Never claim checks that were not run.

---

## Stage 2 Exit Gate

Do not declare Stage 2 complete until:

1. The entire Chae interface has been redesigned, not only the landing page.
2. Monochrome Brutalism is the default visual style for new users.
3. Users can switch between Monochrome Brutalism and Classic in Settings.
4. Both styles persist and render correctly across all locales and routes.
5. The Monochrome Brutalism style contains no emoji, scattered decorative icons, generic AI-dashboard styling, or colorful default gradients.
6. API integration, library data, reader progress, auto-scroll, pinch zoom, and Data Saver remain intact.
7. Responsive, accessibility, visual, and production checks have been performed and their actual results documented.
