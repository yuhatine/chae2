import { describe, expect, it } from 'vitest'
import { mergeRefreshRecord, seriesToLibraryRecord } from './records'
import type { Series } from '@/lib/api/contracts'

function series(overrides: Partial<Series> = {}): Series {
  return {
    id: '11111111-1111-1111-1111-111111111111',
    title: 'Example',
    url: 'https://s1.shinigami.mx/series/x',
    genres: [],
    themes: [],
    subformats: [],
    authors: [],
    artists: [],
    ...overrides
  } as Series
}

describe('library record mapping', () => {
  it('marks the current latest chapter as seen when saving', () => {
    const saved = seriesToLibraryRecord(
      series({ latestChapter: { id: 'chapter-a', number: 4, url: '/chapters/a' } }),
      1000
    )
    expect(saved.seenChapterId).toBe('chapter-a')
    expect(saved.hasNewChapter).toBe(false)
    expect(saved.latestChapter).toEqual({ id: 'chapter-a', number: '4', releasedAt: null })
    expect(saved.addedAt).toBe(1000)
  })

  it('detects a changed latest chapter on refresh', () => {
    const existing = seriesToLibraryRecord(
      series({ latestChapter: { id: 'chapter-a', number: 4, url: '/chapters/a' } }),
      1000
    )
    const refreshed = mergeRefreshRecord(
      existing,
      series({ latestChapter: { id: 'chapter-b', number: 5, url: '/chapters/b' } }),
      2000
    )
    expect(refreshed.latestChapter?.id).toBe('chapter-b')
    expect(refreshed.hasNewChapter).toBe(true)
    expect(refreshed.addedAt).toBe(1000)
    expect(refreshed.lastCheckedAt).toBe(2000)
  })

  it('keeps an unseen badge when the latest chapter is unchanged', () => {
    const existing = seriesToLibraryRecord(
      series({ latestChapter: { id: 'chapter-a', number: 4, url: '/chapters/a' } }),
      1000
    )
    const unseen = { ...existing, hasNewChapter: true, seenChapterId: 'chapter-old' }
    const refreshed = mergeRefreshRecord(
      unseen,
      series({ latestChapter: { id: 'chapter-a', number: 4, url: '/chapters/a' } }),
      2000
    )
    expect(refreshed.hasNewChapter).toBe(true)
  })
})
