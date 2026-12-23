# Data Migration and Preservation

## Existing browser data (source of truth for existing users)

| Key / database | Schema | Contents |
| --- | --- | --- |
| `localStorage["chae-preferences"]` | Zustand persist JSON `{state:{...}, version:3}` | visualStyle, theme, surface, textScale, contrast, reducedMotion, readerLayout, readerDirection, pageFit, autoScrollSpeed, pinchZoom, dataSaver, prefetch, libraryAutoRefresh, refreshIntervalMinutes |
| IndexedDB `chae-library` / store `series` / keyPath `id` | LibraryRecordV1 | Saved comics with latestChapter, seenChapterId, hasNewChapter, addedAt, updatedAt, lastCheckedAt, lastError |
| IndexedDB `chae-progress` / store `progress` / keyPath `chapterId` | ReadingProgress | chapterId, seriesId, chapterNumber, page, totalPages, updatedAt |
| `localStorage["chae-library-last-refresh"]` | number | Last automatic library refresh timestamp |

Legacy preference mappings (already shipped in Chae v3, kept in Java):
- `visualStyle`: `brutal` -> `neobrutalism`, `classic` -> `monochrome`, unknown -> `monochrome`.
- Missing or invalid values fall back to defaults: visualStyle `monochrome`, theme `system`, surface `paper`, textScale `100`, contrast `normal`, reducedMotion `system`, readerLayout `vertical`, readerDirection `ltr`, pageFit `width`, autoScrollSpeed `70` (clamped 20..240), pinchZoom `false`, dataSaver `false`, prefetch `1`, libraryAutoRefresh `true`, refreshIntervalMinutes `60`.

## Target preservation strategy

Vaadin Flow is server-driven, but Chae's promise is that library, progress and settings stay in the browser. The Java UI therefore keeps browser storage as the canonical store through a small typed JavaScript bridge:

1. On every Vaadin page load, a client bootstrap script reads `localStorage["chae-preferences"]`, the IndexedDB `chae-library` and `chae-progress` databases (the exact legacy schemas), and the last-refresh timestamp, then posts the JSON to the server via a `@ClientCallable` method.
2. Java normalizes the payload with the same validation rules as the old Zod schemas and preference normalizer (versioned, idempotent: unknown/ corrupt records are skipped, never silently resetting valid fields).
3. Changes made in Vaadin are normalized in Java and written back by the same bridge: preferences to `localStorage["chae-preferences"]` in Zustand-compatible `{state, version:3}` form, library and progress to the existing IndexedDB stores with the same schema v1 (so the old app could still read them, and so data survives reloads).
4. A session cache keeps the data for server rendering; every mutation writes through to the browser before updating the session.
5. Export/import remains available: the same versioned JSON format `{version:1, product:"chae", exportedAt, items}`. Import validates every item and replaces the library atomically after confirmation.
6. "Clear local data" clears all three browser stores plus the refresh timestamp after an explicit confirmation dialog.

This means an existing Chae user keeps saved comics, reading progress, locale-independent preferences and both style settings on first visit with no manual migration, and no server-side database or user account is introduced.

## Backup and restore

- Export produces `chae-library-YYYY-MM-DD.json`; restore uses the Import control in Library.
- Preferences can be backed up by copying `localStorage["chae-preferences"]`; documented in README.
- Browser storage stays on the user's device; nothing is sent to any third-party service.

## Testing

- Java unit tests cover preference normalization/migration (including brutal/classic mapping and corrupt values) and library/progress validation.
- UI/browser verification exercises migration from seeded legacy IndexedDB and localStorage records, export/import, and clearing.
