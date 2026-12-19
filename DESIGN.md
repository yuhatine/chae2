# Chae — Product Design System and UX Specification

This document is the visual and interaction source of truth for Chae. Follow it during design, implementation, review, and future changes. The goal is a distinctive, calm, editorial comic experience—not a generic AI-generated SaaS dashboard.

## 1. Product character

**Chae** should feel:

- Editorial and image-led, with comic artwork treated as the primary content.
- Calm, precise, modern, and quietly confident.
- Lightweight and comfortable for long reading sessions.
- Familiar enough to use immediately, but not visually interchangeable with a generic dashboard template.
- Equally considered on small phones, tablets, laptops, and large displays.

Avoid visual gimmicks. Design decisions should improve reading, discovery, navigation, or comprehension.

## 2. Art direction and anti-slop rules

### Never use

- Emojis in interface text, navigation, metadata, empty states, or notifications.
- Blue, indigo, or purple as the default brand accent or large gradient backgrounds.
- Random icons beside every label or list item.
- Generic SaaS dashboard layouts, decorative charts, fake metrics, giant hero slogans, or meaningless status cards.
- Glassmorphism, glowing gradient blobs, excessive drop shadows, and ornamental borders.
- Repetitive rounded cards for every content group.
- Oversized pill buttons everywhere or excessive nested containers.
- Motion for decoration or animation that delays an action.
- Unlabeled icon-only controls for important actions.
- Fake content, fake ratings, invented chapter metadata, or placeholder controls presented as functional.

### Prefer

- Strong editorial typography and deliberate text hierarchy.
- Warm or neutral surfaces with one restrained accent color.
- Clear grid, alignment, rhythm, and negative space.
- Fine dividers and subtle surface changes instead of piles of cards.
- Artwork-forward layouts with consistent cover ratios and carefully cropped thumbnails.
- Direct, descriptive labels and compact metadata.
- Functional controls with visible states and clear feedback.
- Minimal, consistent icon usage from one icon family.
- Purposeful asymmetry only when it improves composition or content hierarchy.

## 3. Color system

Create semantic design tokens rather than scattering raw color values throughout components.

Suggested direction (tune after visual testing):

- Base surfaces: warm off-white / parchment-neutral in light mode; deep charcoal / softened ink in dark mode.
- Primary text: high-contrast near-black in light mode; warm near-white in dark mode.
- Secondary text: muted neutral gray with accessible contrast.
- Accent: restrained vermilion, muted coral, burnt orange, or another distinctive warm accent. Pick one and use it consistently.
- Borders: subtle neutral separators.
- Success, warning, and error: semantic colors that remain distinguishable without relying on color alone.

Do not blindly adopt these example hues. Verify contrast for normal text, large text, controls, focus indicators, and disabled states. Avoid pure black/white glare where a softer neutral is more comfortable.

Provide system/light/dark theme support. Theme changes must not cause flashes or hydration mismatch.

## 4. Typography

- Choose a highly legible UI sans-serif with broad Latin/Japanese glyph coverage, plus an optional restrained display face if it improves editorial hierarchy.
- Ensure Japanese and other scripts render cleanly; do not force a Latin-only font across all locales.
- Establish a consistent scale for page titles, section headings, body text, metadata, captions, and controls.
- Reader typography and page imagery must remain comfortable at mobile widths.
- Use line lengths appropriate to the content. Avoid very wide synopsis paragraphs.
- Avoid excessive uppercase, tiny metadata, and low-contrast helper text.
- Use tabular numerals for page counts, progress, and other values where useful.

## 5. Layout and responsive behavior

- Use a consistent spacing scale and a clear content grid.
- Main discovery pages should prioritize browsing and artwork; detail pages should establish identity and then make chapter access obvious.
- Keep desktop content widths readable; do not stretch text and metadata across ultrawide screens.
- Mobile navigation must be compact, reachable, and unambiguous.
- Keep primary actions reachable by thumb on phones without covering content.
- Respect safe-area insets on mobile devices.
- Prevent horizontal overflow at every supported viewport.
- Reserve image dimensions/aspect ratios to minimize cumulative layout shift.
- Use responsive layouts, not a shrunken desktop page.
- Avoid excessive sticky elements. A sticky reader toolbar is acceptable only if it remains compact and does not obstruct pages.

## 6. Navigation and information architecture

Use clear, predictable destinations such as:

- Discover / Home
- Search / Browse
- Library
- Settings

Use the exact naming consistently across locales. Keep the global navigation small. Search should be easy to reach. Reader navigation should be separate from the global browsing shell when a distraction-free mode is active.

Every page should make clear:

- Where the user is.
- What content is being shown.
- What the primary next action is.
- How to go back or dismiss an overlay.

Do not hide essential actions behind ambiguous icons or hover-only behavior.

## 7. Discovery and series detail

- Treat covers as the dominant visual asset. Use a consistent ratio and crop policy.
- Avoid placing every title inside a bulky card. Use a deliberate mix of compact rows, editorial grids, and image-led collections where appropriate.
- Keep titles readable and metadata concise.
- Search and filters should be understandable, keyboard accessible, and usable on mobile.
- Show only metadata actually returned by the API.
- Clearly distinguish loading, no results, empty recommendations, offline, and API errors.
- Do not invent review scores, popularity numbers, badges, or update times.
- Make save-to-library state obvious with a text-accessible control.

## 8. Reader experience

The reader is the highest-priority experience.

- Offer a focused reading mode that minimizes navigation chrome and visual distraction.
- Keep chapter title, page progress, and previous/next chapter actions accessible without permanently covering artwork.
- Page images should preserve natural proportions and avoid unexpected cropping.
- Vertical reading should have a stable continuous flow. Paged reading should provide predictable previous/next behavior.
- Do not infer right-to-left reading order unless the selected mode and page sequence support it.
- Provide clear page loading and retry states that do not resemble broken content.
- Keep overlays and toolbars compact, dismissible, and accessible.
- Save progress without interrupting reading.
- Auto-scroll must have obvious pause/stop controls and a speed setting.
- Pinch zoom is opt-in, off by default, and must not interfere with normal browser gestures when disabled.
- Support keyboard equivalents and reduced motion.

## 9. Image loading and data conservation

Data efficiency is a core UX requirement, not an advanced optimization.

- Load the visible cover/page first; defer below-the-fold images.
- Prioritize the first reader page and limit prefetch to a small configurable window.
- Use bounded concurrent image requests. Cancel stale work when the user changes chapter or leaves the reader.
- Use API image proxy URLs only.
- Respect cache headers and browser caching. Do not add arbitrary cache-busting parameters.
- Avoid preloading entire chapters, hidden galleries, or all covers in a large result set.
- Provide a Data Saver mode that measurably reduces prefetch and background image activity.
- Show stable placeholders and dimensions to prevent layout shifts.
- Avoid automatically downloading high-resolution variants unless the API actually supports them and the user setting allows it.
- Do not fetch images just to calculate dimensions when metadata already supplies them.

## 10. Motion and interaction

- Use Motion for small, meaningful transitions: disclosure, selection, route continuity, and feedback.
- Keep durations short and easing consistent.
- Respect `prefers-reduced-motion` globally.
- Never animate large amounts of comic artwork unnecessarily.
- Do not delay navigation or button responses for an animation.
- Provide immediate visual feedback for save, refresh, loading, failure, and settings changes.
- Ensure touch targets are comfortably sized and gestures do not conflict.
- Avoid hover-only affordances; all functionality must work with touch and keyboard.

## 11. Component rules

- shadcn/ui and Tailwind define the primary component language.
- Chakra UI may be used selectively for a component with a clear technical or accessibility advantage. It must consume the same semantic tokens and must not introduce a second visual language.
- Use one consistent icon set. Icons are supporting cues, not decoration.
- Use icon-only buttons only for universally recognizable actions and always provide an accessible name and tooltip where appropriate.
- Buttons must have clear hierarchy: primary, secondary, subtle/ghost, and destructive.
- Inputs need visible labels, validation, and focus states.
- Dialogs and sheets must manage focus, escape behavior, and mobile sizing correctly.
- Toasts should be brief and non-blocking; do not use them for every minor state change.
- Avoid excessive pill-shaped controls. Use shape intentionally.

## 12. Settings information architecture

Group settings so users can find them without scanning a long undifferentiated form:

1. **Appearance** — theme, reading surface, typography/comfort.
2. **Language** — English, Indonesian, Japanese, Spanish.
3. **Reader** — layout, direction if supported, page fit, auto-scroll, pinch zoom, keyboard controls.
4. **Images & Data** — Data Saver, prefetch behavior, image loading, storage/cache information.
5. **Library** — background refresh, refresh interval, manual update, export/import, local reset.
6. **Accessibility** — reduced motion, contrast, keyboard and focus guidance.
7. **Privacy & Storage** — local data explanation, storage usage, clear data with confirmation.

Use concise descriptions. Put common settings first. Avoid exposing implementation jargon unless accompanied by a plain-language explanation.

## 13. Internationalization and localization

- Locale prefixes: `/en-US`, `/id-ID`, `/ja-JP`, `/es-ES`.
- English is the source language. Translations must be natural, complete, and culturally neutral.
- Do not concatenate translated fragments to form sentences.
- Allow text expansion; buttons and navigation must not break in Indonesian, Japanese, or Spanish.
- Use locale-aware dates and numbers.
- Do not assume all languages use the same line height or text density.
- Ensure labels, accessible names, dialogs, errors, empty states, reader controls, and metadata are translated.
- The document language must match the selected locale.

## 14. Accessibility and comfort

- Target WCAG 2.2 AA where practical.
- Use semantic landmarks, headings, lists, and buttons.
- Provide visible focus indicators and complete keyboard operation.
- Ensure adequate contrast and do not communicate status through color alone.
- Give images meaningful alt text when the API provides useful descriptions; use empty alt text for purely decorative imagery.
- Announce meaningful asynchronous status changes without overwhelming screen readers.
- Respect reduced motion and browser zoom.
- Do not trap users in the reader or settings dialogs.
- Test at 200% zoom and narrow viewport widths.

## 15. Quality review checklist

Before shipping each feature, review:

- Does this look like Chae rather than a generic component-library demo?
- Is every icon necessary?
- Is any emoji present?
- Has blue/indigo/purple become the default accent?
- Are there too many cards, borders, pills, shadows, or gradients?
- Is comic artwork the visual focus where appropriate?
- Is the primary action immediately clear?
- Does the layout work on small phones and wide displays?
- Are all strings translated?
- Does Data Saver actually reduce network work?
- Are image requests routed only through the configured API?
- Does the feature work with keyboard, touch, screen reader, and reduced motion?
- Is the interaction useful without animation?
- Are loading, empty, partial, offline, and error states designed?
- Have actual browser and build checks been run?

If a design choice fails this checklist, revise it before adding more features.

## 16. Implemented visual styles (Stage 2)

Chae now ships two complete visual styles, selected under Settings > Appearance >
Visual style. Monochrome Brutalism is the default for new installations; Classic
keeps the earlier warm editorial language. Both share the same information
architecture, components, behavior, and accessibility contract.

### Selection and persistence

- `data-style="brutal"` (default) or `data-style="classic"` is applied to `<html>`
  by an inline head script before paint and kept live by the preferences provider.
- The preference is stored in `chae-preferences` (schema version 2). Older
  payloads migrate to Brutalism without changing theme, surface, reader, or data
  settings.
- Theme (`system`, `light`, `dark`) is independent of visual style and works in
  both styles. Reading surface (`paper`, `ink`), text scale, and contrast remain
  independent comfort settings.
- Changing style never requires a reload and propagates across open tabs through
  the storage event listener.

### Monochrome Brutalism tokens

| Token | Light | Dark |
| --- | --- | --- |
| background | `#f4f4f0` | `#0d0d0d` |
| surface | `#ffffff` | `#141414` |
| surface-alt | `#e7e7e2` | `#1f1f1e` |
| foreground | `#0b0b0b` | `#f2f2ee` |
| muted-foreground | `#575752` | `#b8b8b2` |
| border | `#c9c9c4` | `#3a3a38` |
| border-strong / accent | `#0b0b0b` | `#f2f2ee` |
| accent-foreground | `#ffffff` | `#0b0b0b` |
| reader-bg (paper) | `#fafaf8` | `#e8e8e3` |
| reader-bg (ink) | `#161412` | `#0d0d0d` |
| radius (xs, sm, md, pill) | `0` | `0` |
| control border width | `2px` | `2px` |
| raised shadow | `5px 5px 0 #0b0b0b` | `5px 5px 0 #f2f2ee` |

- Type: display and UI use the system sans stack with Japanese fallbacks;
  headings are weight 800 with tight tracking. Body text stays at comfortable
  line height.
- Rules: header and footer rules are 3px; section headings use a 3px rule.
- Buttons: primary is solid ink with inverted text; secondary is a 2px outlined
  surface; destructive is an outlined control inverted on hover. State is always
  labelled in text, never color alone.
- Nav: active destination is an inverted block with `aria-current`, the same
  marker at every breakpoint.
- Media: covers stay at 2:3, square corners, with a hard offset shadow reserved
  for the featured cover and dialog panels.
- Reader: surfaces remain neutral and calm; imagery is never framed with heavy
  borders; controls keep 44px targets and the compact sticky toolbar.
- Monochrome means monochrome: destructive and warning semantics use weight,
  outline, and explicit labels rather than hue.

### Classic tokens (refined)

Classic keeps warm parchment and ink surfaces, the vermilion accent, serif
display type, 2/4/7px radii, and the soft raised shadow. It is the same product
with a quieter print character, not a fallback. All component variants, dialogs,
reader controls, skeletons, and states are fully styled in Classic.

### Shared component guidance

- Buttons use `data-variant` and `control-border` so both styles keep explicit
  border hierarchy.
- Inputs and selects use the same control border token and visible labels.
- Dialogs and sheets are squared in Brutalism and rounded in Classic; both use
  the same focus handling, Escape behavior, and entrance motion that is disabled
  under reduced motion.
- Settings radio cards use native radio semantics with a visible "Selected"
  label in addition to the border change.
- Skeletons use neutral tokens only. Empty, error, and not-found panels share one
  state panel treatment per style.
- Reader page images render through the same-origin image gateway at natural
  aspect ratios; Data Saver switches to API low-resolution variants when present
  and otherwise reduces prefetch and concurrency.
- Every surface restyled here must remain keyboard operable, screen-reader
  labelled, and free of horizontal overflow at 360, 430, 768, 1366, and 1600px.
