# Stage 2 redesign plan

## Audit method

Baseline screenshots were captured with Playwright at phone, tablet, laptop, and
wide-desktop sizes across every route and state, with real covers loaded from the
local comic API. Files: `artifacts/stage2-before/` (gitignored, regenerated with
`node scripts/capture.mjs`).

`PLAN.md` referenced by the stage brief does not exist in this repository; the
current implementation, `DESIGN.md`, `AGENTS.md`, and `stage-1.md` served as the
planning inputs instead.

## Observed weaknesses of the current UI

1. **Weak display hierarchy.** Serif headings are light-weight at every level,
   so page titles, section titles, and card titles read as one tone. The home
   masthead does not carry the page.
2. **Generic soft geometry.** Rounded corners, hairline borders, and pale gray
   surfaces read as a standard bootstrap-era template rather than an editorial
   comic product.
3. **Low density contrast.** Metadata, views, dates, and chapter numbers are all
   small muted gray text. Rows look interchangeable: popular, latest, library,
   and chapters use the same pattern.
4. **Header/footer thinness.** Navigation active state is a pale gray pill;
   theme and locale controls look like plain browser widgets. The shell does not
   frame the page.
5. **Uniform tiles.** Section grids are identical rows of rounded tiles with the
   same caption treatment; the hero cover does not gain editorial weight from
   size alone because the title and rules around it are quiet.
6. **Soft state panels.** Empty, error, not-found, and skeleton states use pale
   dashed boxes that do not belong to a bold product language.
7. **Inconsistent action hierarchy.** Red is used for the primary accent
   everywhere (links, primary buttons, badges), so primary actions, links, and
   decoration compete at the same intensity.

## Redesign scope and checklist

All surfaces are in scope; the redesign is token-driven plus targeted markup:

1. **Design tokens (both complete systems):**
   - `data-style="monochrome"` default; `data-style="neobrutalism"` second
     complete style.
   - Monochrome: white/black/neutral surfaces, fine rules, restrained display
     weight, underlined active navigation, soft elevation.
   - Neobrutalism: strict monochrome, square geometry, 2px outlines, hard offset
     shadow only on dialogs and the featured cover, heavy sans display type,
     bold rules, inverted active states.
2. **Global shell:** header with strong rule and inverted active nav; square
   theme/locale controls; footer rule; neobrutalist offline bar.
3. **Discovery:** oversized home title, editorial section rules, asymmetric hero
   with hard-shadow cover, heavier popular list, restyled update rows.
4. **Search:** editorial filter sidebar, 2px controls, firmer results header,
   clearer pagination states.
5. **Series detail:** display title scale, heavy cover rule in Neobrutalism, firmer
   facts, chapter rows with strong rules, save action hierarchy.
6. **Library:** stronger status/action hierarchy, squared rows and states.
7. **Reader:** stays calm; squared toolbar, crisp controls dialog, neutral page
   stage, hard-shadow dialog only where functional.
8. **Settings:** Visual Style radio selector (Monochrome default), section navigation
   rail, squared inputs, consistent switch/slider treatments.
9. **System states:** squared empty/error/not-found panels, monochrome skeletons.
10. **Localization and accessibility:** all new labels translated in four
    locales; selection indicated by text, not color; contrast verified for both
    styles in light and dark.

## Verification checklist (Task 2.5)

- Both styles at 360×800, 430×930, 768×1024, 1366×768, 1600×1000.
- All locales, with Japanese line-height and long Spanish/Indonesian labels.
- Style switch on multiple routes and inside the open reader.
- System/light/dark interplay with both styles.
- Keyboard, focus, labels, contrast, zoom, touch targets, reduced motion.
- Dialogs, menus, reader gestures, auto-scroll, pinch zoom, library refresh,
  image loading.
- Formatting, lint, typecheck, unit tests, production build, visual regression.
- `DESIGN.md` and README updated with final tokens and the Visual Style setting.
