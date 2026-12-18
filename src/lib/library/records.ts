import type { Series } from '@/lib/api/contracts'

export function chapterNumberText(value: unknown): string | null {
  if (typeof value === 'number' && Number.isFinite(value)) return String(value)
  if (typeof value === 'string' && value.trim() !== '') return value.trim()
  return null
}

export function seriesToLibraryRecord(series: Series, now = Date.now()) {
  const latestChapterId = series.latestChapter?.id ?? null
  return {
    id: series.id,
    title: series.title,
    cover: series.cover ?? null,
    format: series.format ?? null,
    status: series.status ?? null,
    latestChapter: series.latestChapter
      ? {
          id: series.latestChapter.id,
          number: chapterNumberText(series.latestChapter.number),
          releasedAt: series.latestChapter.releasedAt ?? null
        }
      : null,
    totalChapters: series.totalChapters ?? null,
    addedAt: now,
    updatedAt: now,
    lastCheckedAt: null,
    seenChapterId: latestChapterId,
    hasNewChapter: false,
    lastError: null
  }
}

export function mergeRefreshRecord(
  existing: {
    id: string
    title: string
    cover: string | null
    format: string | null
    status: string | null
    latestChapter: { id: string; number: string | null; releasedAt: string | null } | null
    totalChapters: number | null
    addedAt: number
    updatedAt: number
    lastCheckedAt: number | null
    seenChapterId: string | null
    hasNewChapter: boolean
    lastError: string | null
  },
  series: Series,
  now = Date.now()
) {
  const previousLatest = existing.latestChapter?.id ?? null
  const nextLatest = series.latestChapter?.id ?? null
  const latestChanged = Boolean(nextLatest && nextLatest !== previousLatest)
  const unseen = latestChanged
    ? nextLatest !== existing.seenChapterId
    : existing.hasNewChapter && Boolean(nextLatest && nextLatest !== existing.seenChapterId)

  return {
    ...existing,
    title: series.title || existing.title,
    cover: series.cover ?? existing.cover,
    format: series.format ?? existing.format,
    status: series.status ?? existing.status,
    latestChapter: series.latestChapter
      ? {
          id: series.latestChapter.id,
          number: chapterNumberText(series.latestChapter.number),
          releasedAt: series.latestChapter.releasedAt ?? null
        }
      : existing.latestChapter,
    totalChapters: series.totalChapters ?? existing.totalChapters,
    updatedAt: series.updatedAt ? Date.parse(series.updatedAt) || now : now,
    lastCheckedAt: now,
    hasNewChapter: unseen,
    lastError: null
  }
}
