# Frontend Feature Inventory

Source of truth: `yuhatine/Chae` at `3548aac` (the repository was later recreated as `yuhatine/chae2` with the same content; Next.js 16, React 19, TypeScript, Zustand, idb, next-intl).

## Routes

| Old route | Feature | New Vaadin route |
| --- | --- | --- |
| `/[locale]` | Discover: intro, hero, recommended reading, popular today, projects, latest updates | `/` |
| `/[locale]/search` | Search + filters + sorted/paginated catalog | `/search` |
| `/[locale]/popular` | Popular by period (daily/weekly/all_time), load more | `/popular` |
| `/[locale]/recommendations` | Recommendation collections | `/recommendations` |
| `/[locale]/recommendations/[slug]` | One collection | `/recommendations/{slug}` |
| `/[locale]/series/[id]` | Series detail, stats, metadata, tags, actions, chapters, reviews, similar | `/series/{id}` |
| `/[locale]/library` | Saved comics, refresh, progress, export/import, clear | `/library` |
| `/[locale]/reader/[seriesId]/[chapterId]` | Reader | `/reader/{seriesId}/{chapterId}` |
| `/[locale]/settings` | All preferences | `/settings` |
| `/[locale]/[...slug]` | Not found | `/{unknown}` -> not found view |

Legacy locale-prefixed deep links such as `/en-US/series/{id}` remain usable: a servlet filter strips a leading supported locale segment, applies it to the session/cookie, and redirects to the canonical route.

## Feature list

### Shell and navigation
- Persistent header with Chae wordmark, primary navigation (Discover, Search, Library, Settings), theme toggle, locale switcher, mobile menu dialog.
- Mobile menu contains nav links, language selector, theme, Data Saver toggle, reduced-motion toggle.
- Footer, offline banner, skip-to-content link.

### Discovery and catalog
- Home aggregation from `/v1/home` plus recommendation collection list.
- Search page: query, type, status, format, subformat, genre, theme, author, artist, minimum chapters, sort, sort order; 24 per page; previous/next pagination; filter panel collapses to a dialog on small screens; clear filters.
- Popular page: period tabs, load more with cursor pagination.
- Recommendations list and collection pages with series grids.

### Series detail
- Cover, title, alternative title, facts (status, format, type, year), authors, artists, synopsis, stats (rating with count, views, bookmarks, total chapters), genre/theme/subformat links to search.
- Start/continue reading action; save to library; chapters panel with newest/oldest sort and load more; reviews (spoiler hidden behind disclosure); similar series.

### Library
- Saved records with cover, title, format, status, latest chapter, progress, new-chapter badge, last checked time.
- Refresh (manual + automatic when Chae opens and at interval 15/30/60/180 minutes, minimum interval between runs), status messages (ok, partial, offline, rate limited, error), next refresh time.
- Open series / continue reading action, remove item.
- Export library as versioned JSON (`{version:1, product:"chae", exportedAt, items}`), import, clear library (also clears progress).

### Reader
- Image sequence with stable aspect-ratio sizing based on API width/height, lazy loading with bounded concurrency, first page priority, per-page error + retry, loading skeleton with page label.
- Layout vertical scroll / paged, paged direction ltr/rtl, page fit width/height, chapter navigation (previous/next chapter), chapter end/start links.
- Current page progress and resume banner ("Continue at page N" / "Start from the beginning").
- Auto-scroll in vertical mode: start/pause/resume/stop, speed slider 20..240 px/s, pauses on manual scroll/touch/keys/visibility, stops at end with notice.
- Opt-in pinch zoom (off by default), zoom in/out/reset, 100%-300% in 25% steps, keyboard `+`/`-`/`0`.
- Keyboard shortcuts: `PageDown`/`Space`/arrows for paged navigation, `Home`/`End`, `Escape` closes dialogs.
- Data Saver: low-resolution pages when available, disables prefetch, shows notice.
- Prefetch N pages ahead (0..3) in paged layout; ignored when Data Saver is on.
- Progress persisted per chapter (chapterId, seriesId, chapterNumber, page, totalPages, updatedAt), restore prompt, clears new-chapter badge for the latest chapter.
- Mark chapter as seen in library, save series from reader toolbar.

### Settings
- Appearance: visual style (Monochrome default / Neobrutalism), theme (system/light/dark), reading surface (paper/ink), text size (100/112.5/125%).
- Language: en-US, id-ID, ja-JP, es-ES.
- Reader: layout, paged direction, page fit, auto-scroll speed, pinch zoom, reader shortcuts help.
- Images and data: Data Saver, page prefetch (0..3).
- Library: background refresh toggle, refresh interval, refresh now, open library.
- Accessibility: reduced motion (system/always), contrast (normal/strong), keyboard focus guidance.
- Privacy and storage: estimated storage usage, local-only statement, clear all local data with confirmation, clear reader page cache.

### States
- Loading skeletons, empty states, error states with retry, offline, rate-limited, upstream unavailable, not found.

## Localization

Keys live in `src/messages/{en-US,id-ID,ja-JP,es-ES}.json` (407 lines each, identical key sets). ICU plural syntax is used for counts. Java uses the same JSON files copied verbatim into resources and formats with ICU4J MessageFormat, preserving every translated string and plural rule.

## Visual styles

- **Monochrome (default):** white `#ffffff` / surface `#fafafa` / foreground `#101010`, muted `#565654`, border `#d6d6d3`, accent `#101010`; radii 2/3/5px; 1px control borders; dark theme `#111110` / `#181817` / `#f0f0ed`.
- **Neobrutalism:** background `#f4f4f0` / surface `#ffffff` / foreground `#0b0b0b`, border `#c9c9c4`, strong border `#0b0b0b`; radius 0; 2px control borders; `5px 5px 0` offset shadow on dialogs and featured cover; dark theme `#0d0d0d` / `#141414` / `#f2f2ee`.
- Both are strictly monochrome (no color accents). Theme (system/light/dark), reading surface, contrast, reduced motion, and text scale are separate and work in both.
