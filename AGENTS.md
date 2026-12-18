# Chae — Persistent Agent Instructions

These rules apply to every AI agent and contributor working in this repository.

## Product scope

- Product name: Chae.
- This repository is the web client for the existing anonymous comic REST API.
- Do not add accounts, authentication, server-side user profiles, or cross-device sync unless the API and product owner explicitly authorize them.
- The browser must never call Shinigami upstream API or CDN directly. Use the configured comic API and its image proxy exclusively.

## Required stack

- Latest stable Next.js available at implementation time, App Router, TypeScript strict mode.
- Tailwind CSS and shadcn/ui are the primary styling/component foundation.
- Motion for restrained transitions.
- Zustand for appropriately scoped client state.
- Chakra UI is required as a technology but must be integrated selectively; no duplicate component systems, competing theme providers, conflicting CSS resets, or inconsistent design tokens.
- Use current official documentation for version-sensitive decisions. Do not copy deprecated Next.js patterns.

## Required harness skills

- At the start of work, inspect the installed harness skill catalog.
- Read and apply relevant installed skills for frontend design, Next.js, accessibility, performance, testing, and browser automation.
- Use actual installed skill instructions; never invent skill names or claim to have used unavailable skills.

## Language

- Code, identifiers, comments, logs, technical documentation, tests, and commit messages must be professional English.
- UI must be fully localized in English (`en-US`), Indonesian (`id-ID`), Japanese (`ja-JP`), and Spanish (`es-ES`).
- English is the source translation.
- No emojis in the product UI or technical artifacts.

## Anti-slop visual rules

- Follow `DESIGN.md`.
- No generic AI dashboard aesthetic, blue/indigo/purple default gradients, glassmorphism, decorative blobs, excessive shadows, or repetitive rounded cards.
- No icon scatter. Use a consistent icon family sparingly; prefer text labels.
- No decorative motion or animations that delay user actions.
- Comic artwork and reading comfort take priority over ornamental UI.
- Every visible control must work. No fake buttons or placeholder interactions.
- Keep hierarchy, spacing, contrast, and responsive behavior intentional.

## API integration

- The real API implementation/OpenAPI is the source of truth. Do not invent endpoints, fields, filters, image variants, or pagination semantics.
- Centralize typed API access and error handling.
- Respect API rate limits, cache headers, pagination, and cancellation.
- Do not leak upstream URLs, internal errors, secrets, or stack traces.
- Use the API's image proxy URLs only. Never rewrite them into CDN URLs.
- Avoid duplicate requests and uncontrolled retries/prefetch.

## i18n and routing

- All app pages use locale-prefixed paths: `/en-US`, `/id-ID`, `/ja-JP`, `/es-ES`.
- Root `/` negotiates from `Accept-Language`, with English fallback.
- Persist explicit user language choice in a cookie and prefer it over browser detection.
- Use the current routing conventions of the installed Next.js version.
- Localize navigation, content labels, settings, reader controls, errors, empty states, metadata, and accessibility labels.
- Set correct document language and locale-aware formatting.

## Library and data usage

- Library data is local to the browser/device unless an explicitly supported sync service is added.
- Refresh saved comics in the background on a new app session/open, not on every render or navigation.
- Use bounded concurrency, deduplication, cooldowns, cache-aware requests, and failure isolation.
- Never erase local library data because an API refresh failed.
- Data Saver must materially reduce speculative requests and prefetching.
- Avoid loading entire chapters up front. Prioritize visible pages and keep prefetch bounded.
- Respect metered connections and avoid aggressive polling.

## Reader behavior

- Persist reading progress locally and restore it safely.
- Auto-scroll must be controllable and clean up scheduled work.
- Pinch zoom is disabled by default and requires explicit opt-in.
- Preserve normal browser gestures when pinch zoom is off.
- Support keyboard navigation, reduced motion, touch, and screen readers.

## Engineering quality

- Prefer Server Components; use Client Components only for interactive/browser-specific behavior.
- Keep modules cohesive and files reasonably sized. Avoid giant components/stores and needless abstraction.
- Avoid `any`, unsafe casts, duplicate state, and unnecessary dependencies.
- Model loading, empty, partial, offline, rate-limited, and error states explicitly.
- Use semantic HTML, accessible names, visible focus, keyboard support, and sufficient contrast.
- Keep environment secrets server-side. Commit only placeholder environment examples.
- Inspect Git state before edits. Never force-push, rewrite history, make a repository public, or overwrite user work.
- Do not claim a test, build, browser check, or skill use succeeded unless it actually did.

## Required verification

Run the repository's relevant scripts and, at minimum, verify:

- formatting
- lint
- strict TypeScript checks
- unit/component tests
- production build
- responsive browser checks
- locale negotiation and persistence
- reader interactions and cleanup
- library refresh bounds and failure handling
- Data Saver network behavior
- image requests staying on the API origin
- accessibility and reduced-motion behavior

Record actual commands and outcomes. Document any unavailable tool or environment limitation honestly.
