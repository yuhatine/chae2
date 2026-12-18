# Initialization Prompt — Chae Web Client

You are the lead product designer, frontend architect, and implementation agent building **Chae**, a polished, lightweight web client for the existing anonymous comic REST API in this workspace. This is a real implementation task, not a design-only exercise.

## 1. Start by understanding the existing API

Before writing application code:

- Inspect the repository, its Git state, project documentation, OpenAPI specification, route handlers, response examples, configuration, and tests.
- Identify the actual API base URL configuration, endpoint paths, query parameters, response envelopes, pagination model, error schema, image proxy URL format, cache headers, and rate limits.
- Treat the implemented API and its OpenAPI/documentation as the source of truth. Do not assume endpoint names or response fields from an earlier plan. If documentation and implementation disagree, verify the implementation and document the discrepancy.
- Never call or expose the upstream Shinigami API/CDN directly from the browser. All comic data and image requests must go through the existing API, including its `/cdn-img/proxy/{hash}` image route.
- If the API repository is adjacent or available as a separate workspace, inspect it read-only as needed. Do not modify the API project unless explicitly required to resolve a blocking contract issue.

## 2. Required harness skills and research

- Inspect the installed skills available in the agent harness before implementation. Discover the available skill catalog and read the instructions for every relevant installed skill, especially frontend design, Next.js, accessibility, performance, testing, and browser automation.
- Actually apply relevant skills during design, implementation, and verification. Do not merely state that skills were consulted.
- Research current official documentation when version-sensitive: Next.js App Router, React, Tailwind CSS, shadcn/ui, Motion, Zustand, Chakra UI, browser APIs, and i18n. Prefer official docs and maintained packages.
- Use available browser or visual-testing tools to inspect the running application at desktop, tablet, and mobile sizes. If the harness provides a browser skill, use it.
- Do not invent skill names or claim a skill was used if it is not installed.

## 3. Product and stack

- Product name: **Chae**.
- Build with the latest stable Next.js version available at implementation time, using the App Router and TypeScript.
- Required technologies: shadcn/ui, Tailwind CSS, Motion, Zustand, and Chakra UI.
- Establish one coherent visual system. Use shadcn/ui + Tailwind as the primary component and styling foundation; use Motion for restrained, purposeful transitions; use Zustand for client-side state. Integrate Chakra UI selectively where it adds a distinct capability and can coexist cleanly. Do not create competing themes, duplicate primitives, conflicting resets, or two parallel design systems. If Chakra UI cannot be integrated without harming consistency, explain the concrete issue and choose the smallest coherent integration rather than importing it indiscriminately.
- Use the package manager already established in the repository. If none exists, choose one and commit its lockfile.
- Use server components by default. Add client components only where interaction or browser APIs require them.

## 4. Product requirements

Build a responsive comic discovery, library, and reading experience with:

1. **Enhanced reader:** focused reading layout, reliable chapter navigation, configurable reading direction/layout where supported by the source data, page progress, keyboard/touch controls, and a clean reading surface.
2. **Automatic library updates:** whenever the site is opened, quietly refresh saved comics' metadata and latest chapter information from the API. Run this in the background with bounded concurrency, deduplication, sensible caching, failure isolation, and visible last-updated/status information. Do not repeatedly refetch on every component render or overwhelm the API.
3. **Fast image loading:** optimize cover and chapter-page loading with lazy loading, prioritized loading for the first visible content, bounded prefetching, stable dimensions/placeholders, retry behavior, and cancellation when no longer needed.
4. **Auto-scroll:** optional reader auto-scroll with accessible start/pause/resume, speed control, and persistence.
5. **Optional pinch zoom:** pinch-to-zoom is opt-in and disabled by default until enabled by the user. It must not interfere with ordinary page navigation or browser gestures when off.
6. **Comprehensive settings:** provide a clear settings area for appearance, reading behavior, image/data usage, language, accessibility, library synchronization, and privacy/storage controls.

## 5. Visual and interaction direction — anti-slop

The UI must look intentionally art-directed, not like a generic AI-generated dashboard.

- No emoji anywhere in product UI, labels, empty states, metadata, or navigation.
- Do not scatter icons across every row or card. Use icons only when they materially improve recognition; prefer clear text labels. Use one consistent icon family and consistent stroke/size.
- Do not default to blue, indigo, or purple gradients. Choose a restrained, editorial palette with warm neutral surfaces and one considered accent; validate contrast in both light and dark themes.
- Avoid generic dashboard cards, excessive rounded rectangles, glassmorphism, gradient blobs, oversized hero slogans, gratuitous shadows, and decorative charts.
- Establish strong typography, hierarchy, spacing, grid, and image composition. Comic artwork should be the visual focus.
- Use deliberate, consistent density and alignment. Avoid ambiguous controls, unlabeled icon-only actions, visual noise, and unnecessary motion.
- Use 21st.dev and React Bits (the user's reference “reactbits.devn” is interpreted as React Bits at reactbits.dev), plus other credible references, for inspiration only. Do not copy a template blindly; adapt patterns to Chae's reading and library workflows.
- Motion should clarify state changes and navigation, remain subtle, respect `prefers-reduced-motion`, and never delay core actions.

## 6. Internationalization

Support these locale routes:

- English: `/en-US` (default language)
- Indonesian: `/id-ID`
- Japanese: `/ja-JP`
- Spanish: `/es-ES`

Requirements:

- Detect the visitor's preferred language from `Accept-Language` on the first visit and redirect to the matching locale path. English is the fallback.
- Respect a previously selected locale using a durable preference (cookie is preferred); explicit user choice must override automatic detection.
- Every navigable page must live under a locale prefix. Root `/` should negotiate and redirect; do not render a second unlocalized copy.
- Use locale-aware links, metadata, date/number formatting, and translated navigation, settings, reader controls, errors, and empty states.
- English is the canonical source language for translation keys. Provide complete, natural translations for Indonesian, Japanese, and Spanish; do not machine-fill partial translations or leave visible mixed-language UI.
- Set the correct `<html lang>`, use locale-aware metadata, and avoid hydration mismatches during locale negotiation.
- Use a maintained i18n solution compatible with the current Next.js App Router. Verify current recommended integration instead of inventing middleware behavior.

## 7. Data efficiency and performance

- Treat data conservation as a first-class feature, especially for mobile users on metered connections.
- Provide a Data Saver mode and configurable image quality/loading behavior.
- Do not preload entire chapters or large image collections. Load visible pages first and prefetch only a small, bounded number of next pages.
- Avoid duplicate API calls, use request deduplication, appropriate server/client caching, conditional requests when supported, and bounded background refresh.
- Respect API rate limits and cache headers. Do not add aggressive polling.
- Use responsive image sizing only when supported by the API; do not fabricate image variants or query parameters.
- Avoid unnecessary JavaScript, heavy dependencies, layout shifts, and blocking client-side fetching.
- Measure real performance and bundle size. Target good Core Web Vitals on mid-range mobile devices, not just a desktop Lighthouse score.

## 8. Engineering standards

- Use TypeScript strictly. Avoid `any`, unsafe casts, giant components, monolithic stores, and arbitrary abstractions.
- Organize by feature and responsibility: API client/contracts, locale routing, discovery, library, reader, settings, shared UI, and state.
- Validate external/API data at boundaries where useful. Model loading, empty, partial, offline, rate-limited, and error states explicitly.
- Make the UI accessible: semantic HTML, keyboard support, visible focus, correct labels, sufficient contrast, screen-reader status, reduced motion, and touch targets.
- Never put API secrets in browser bundles. Use server-side environment variables for private configuration. The API base URL may be public only if it contains no secret.
- Do not expose upstream hostnames or bypass the API image proxy.
- Keep all code, identifiers, comments, logs, errors, tests, commit messages, and technical documentation in professional English. UI translations are the explicit exception and must use the four requested locales.
- No emojis, filler comments, decorative ASCII banners, fake features, dead controls, or placeholder interactions presented as finished.

## 9. Git and delivery behavior

- Inspect Git status, remotes, branch, and history before modifying anything. Preserve existing work.
- If this is a new frontend repository, initialize Git only when needed. Check `gh auth status`; if no suitable remote exists and repository creation is possible, create a **private** GitHub repository. Never make it public, overwrite a remote, force-push, or rewrite history.
- Do not commit secrets, `.env` files, credentials, or user data. Provide `.env.example` with placeholders only.
- Implement the stages in order: read `stage-0.md`, complete it, then read and complete `stage-1.md`. Follow `AGENTS.md` and `DESIGN.md` throughout.
- Run formatting, lint, type checks, unit/component tests, production build, and available browser/accessibility checks. Report only commands that were actually run and results that were actually observed.
- Do not stop after planning or scaffolding. Build the working application, verify it, and document remaining limitations.

Begin by inspecting the existing API contract, repository, and installed harness skills. Then proceed with Stage 0.
