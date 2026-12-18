# Stage 0 — Foundation, Product System, and Core Application

Complete every task sequentially. Do not move to Stage 1 until the acceptance criteria for this stage are verified. Read `00-preamble.md`, `AGENTS.md`, and `DESIGN.md` first.

## Task 0.1 — Repository, API Contract, and Harness Reconnaissance

### Context

Chae is a web client for an already implemented anonymous comic REST API. The exact deployed route and payload contract must be discovered from the real API implementation and its documentation.

### Goal

Establish a safe, evidence-based foundation before building UI.

### Requirements

- Inspect Git status, remotes, project structure, package manager, existing app, environment files, API documentation/OpenAPI, handlers, tests, and sample responses.
- Produce a concise internal API contract map covering home/discovery, catalog/search/filters, popularity, recommendations, taxonomy, series detail, similar series, reviews, chapters, chapter detail, pagination, errors, image proxy, rate limits, and cache semantics. Include only capabilities that actually exist.
- Record exact request/response types and nullable/optional fields. Identify any missing API capability that blocks a requested UI feature; do not silently fabricate it.
- Discover installed harness skills and read all relevant frontend, design, Next.js, accessibility, performance, and browser-testing skill instructions. Use available browser tools later.
- Check current official documentation for the selected Next.js/i18n/library versions.
- Inspect GitHub CLI authentication. Preserve existing remotes and user changes; create a private remote only if appropriate and safe.
- Establish project scripts and environment configuration. Keep API base URL configurable and never hardcode a private deployment address.

### Acceptance

- A written API contract map exists in project documentation or a focused internal design note.
- No API route or field has been invented.
- Installed relevant skills have been identified and read.
- Git state and remote decisions are documented; no existing work was overwritten.
- A clean baseline can be installed and checked.

## Task 0.2 — Next.js App Router Foundation and Architecture

### Context

The app must be fast, maintainable, responsive, and compatible with current stable Next.js.

### Goal

Create the production-ready application skeleton and clear feature boundaries.

### Requirements

- Use the latest stable Next.js available at implementation time, App Router, TypeScript strict mode, and the repository's package manager.
- Set up Tailwind CSS and shadcn/ui as the primary design system.
- Add Motion for restrained interaction and route transitions. Add Zustand for well-scoped client state.
- Integrate Chakra UI selectively and coherently; avoid conflicting global resets, duplicated primitives, duplicate theme tokens, and two competing component systems.
- Prefer React Server Components for data-driven pages. Isolate browser-dependent functionality into small client components.
- Organize clear modules for API access/contracts, i18n, discovery, series, library, reader, settings, shared components, state, and utilities. Avoid giant files and over-fragmentation.
- Add robust loading, error, not-found, and offline-aware UI states. Include route-level boundaries where useful.
- Configure metadata, fonts, icons, theme color, manifest if appropriate, and a neutral Chae identity. Do not add fake branding beyond the requested product name.
- Add `.env.example`, `.gitignore`, formatting/lint/typecheck/test/build scripts, and a concise README.
- Ensure all controls are real and functional; no decorative dead-end buttons.

### Acceptance

- A production build succeeds.
- TypeScript strict checks and lint pass.
- Architecture separates server data access from client interaction state.
- No secrets are bundled into client code.
- No unnecessary dependency or duplicate styling system has been introduced.

## Task 0.3 — Design System and Responsive Application Shell

### Context

The app should feel like a carefully designed editorial comic product, not a generic generated dashboard.

### Goal

Implement the visual language and reusable shell before feature pages.

### Requirements

- Follow `DESIGN.md` as the source of truth for design tokens, layout, typography, components, and anti-slop rules.
- Create light and dark themes with a restrained neutral palette and a distinctive non-blue accent. Do not use blue/indigo/purple as the default accent.
- Establish typography scale, spacing, content widths, borders, surfaces, image treatment, focus styles, and responsive breakpoints.
- Build responsive header/navigation, mobile navigation, search entry point, locale switcher, theme control, and settings access.
- Use text labels as the default. Avoid icon clutter; use a consistent icon set only where it materially improves comprehension.
- Use comic cover art as editorial content, not decorative filler. Maintain consistent image ratios and reserve dimensions to prevent layout shift.
- Add purposeful empty, skeleton, error, and offline states.
- Ensure accessible keyboard navigation, visible focus, semantic landmarks, sufficient contrast, and reduced-motion support.
- Verify layouts at narrow phones, large phones, tablets, laptops, and wide desktops.

### Acceptance

- Shared shell and tokens are implemented, not merely documented.
- Visual hierarchy is consistent across breakpoints.
- No emoji, random icon scatter, generic blue gradient, glassmorphism, or excessive card treatment.
- Contrast, keyboard navigation, reduced motion, and responsive behavior are checked.

## Task 0.4 — Locale Routing and Complete i18n Foundation

### Context

Chae supports English, Indonesian, Japanese, and Spanish with locale-prefixed routes.

### Goal

Implement reliable locale negotiation and translation infrastructure.

### Requirements

- Implement `/en-US`, `/id-ID`, `/ja-JP`, and `/es-ES` routes using a maintained App Router-compatible i18n library.
- Root `/` negotiates from `Accept-Language` and redirects to the best supported locale. English is the fallback.
- Persist explicit locale selection in a cookie; explicit choice takes precedence over browser language on later visits.
- Use the current Next.js routing conventions for the installed version. Do not blindly copy deprecated middleware examples.
- Ensure every route, link, redirect, not-found page, and metadata path preserves locale.
- Set `<html lang>` correctly and use locale-aware date/number formatting.
- Create complete translation dictionaries for navigation, common actions, discovery, library, reader, settings, errors, accessibility labels, and empty/loading states.
- English is the source dictionary. Indonesian, Japanese, and Spanish must be natural and complete; do not leave visible hardcoded English in non-English locales.
- Avoid hydration mismatch and locale flicker. Do not rely on client-only detection after rendering.

### Acceptance

- First visit redirects correctly for each supported `Accept-Language` case.
- Explicit locale selection persists and overrides browser preference.
- All app routes are locale-prefixed and internal links preserve locale.
- All visible shared UI has complete translations in all four locales.
- Locale metadata and `<html lang>` are correct.

## Task 0.5 — Typed API Client and Data Access Layer

### Context

All comic content and images must flow through the existing API, not directly from the upstream scraper site.

### Goal

Create a typed, cache-aware API integration that is safe for server and browser use.

### Requirements

- Implement a centralized API client based on the exact API contract discovered in Task 0.1.
- Define typed request/response contracts and validate untrusted response boundaries where practical.
- Keep the API base URL configurable through environment variables. Separate server-only configuration from values safe for the browser.
- Use server-side fetching for initial page data where appropriate. Use client fetching only for interactive pagination, refresh, and reader controls.
- Respect API cache headers, rate limits, pagination, error envelopes, and retry guidance. Do not retry non-idempotent operations.
- Deduplicate identical requests and prevent waterfalls. Avoid duplicate fetches across server/client boundaries where practical.
- Normalize API errors into useful user-facing states without exposing internal URLs, stack traces, or raw upstream payloads.
- Treat API-provided image URLs as opaque service URLs. Validate that image requests target the configured API origin and the API's image proxy route; never rewrite them into upstream CDN links.
- Provide typed query keys/cache policies and cancellation support. Do not create a global store for server-owned data unnecessarily.
- Add mocked API fixtures and tests for success, empty, partial, malformed, rate-limited, offline, and server-error responses.

### Acceptance

- API integration uses actual routes and payloads only.
- No browser request bypasses the API to contact Shinigami upstream hosts.
- Error and cancellation handling are tested.
- API client types and tests reflect the real API contract.
- Initial route data can render without an unnecessary client-side loading waterfall.

---

## Stage 0 Exit Gate

Before Stage 1:

- Run formatter, lint, typecheck, unit tests, and production build.
- Verify locale negotiation and the responsive shell in a real browser if available.
- Review bundle size and remove unnecessary packages.
- Summarize the actual API contract, installed skills used, architecture, checks run, and any API limitations.
- Do not mark an unverified criterion complete.
