import { describe, expect, it } from 'vitest'
import {
  hasNewChapter,
  normalizeStoredRecord,
  parseLibraryExport,
  serializeLibraryExport,
  type LibraryRecordV1
} from './library-schema'

function record(overrides: Partial<LibraryRecordV1> = {}): LibraryRecordV1 {
  return {
    id: '11111111-1111-1111-1111-111111111111',
    title: 'Example',
    cover: '/cdn-img/proxy/' + 'A'.repeat(43),
    format: 'Manhwa',
    status: 'Ongoing',
    latestChapter: { id: '97d6e8e9-fc28-44df-a80d-b353c1a5901e', number: '8', releasedAt: null },
    totalChapters: 12,
    addedAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
    lastCheckedAt: null,
    seenChapterId: '97d6e8e9-fc28-44df-a80d-b353c1a5901e',
    hasNewChapter: false,
    lastError: null,
    ...overrides
  }
}

describe('library record validation', () => {
  it('accepts valid stored records', () => {
    expect(normalizeStoredRecord(record())).not.toBeNull()
  })

  it('rejects corrupt records', () => {
    expect(normalizeStoredRecord(null)).toBeNull()
    expect(normalizeStoredRecord({ title: 'No id' })).toBeNull()
    expect(normalizeStoredRecord({ ...record(), addedAt: 'yesterday' })).toBeNull()
    expect(normalizeStoredRecord({ ...record(), hasNewChapter: 'yes' })).toBeNull()
  })

  it('derives the new-chapter badge only from unseen latest chapters', () => {
    expect(hasNewChapter(record({ hasNewChapter: true, seenChapterId: 'old' }))).toBe(true)
    expect(
      hasNewChapter(
        record({ hasNewChapter: true, seenChapterId: '97d6e8e9-fc28-44df-a80d-b353c1a5901e' })
      )
    ).toBe(false)
    expect(hasNewChapter(record({ hasNewChapter: false, seenChapterId: 'old' }))).toBe(false)
  })
})

describe('library export and import', () => {
  it('round-trips a versioned export', () => {
    const items = [record()]
    const serialized = serializeLibraryExport(items)
    const parsed = parseLibraryExport(JSON.parse(serialized))
    expect(parsed).toEqual(items)
  })

  it('rejects files that are not Chae exports', () => {
    expect(
      parseLibraryExport({ version: 2, product: 'chae', exportedAt: '', items: [] })
    ).toBeNull()
    expect(
      parseLibraryExport({ version: 1, product: 'other', exportedAt: '', items: [] })
    ).toBeNull()
    expect(
      parseLibraryExport({ version: 1, product: 'chae', exportedAt: '', items: [{}] })
    ).toBeNull()
    expect(parseLibraryExport('not json')).toBeNull()
  })
})
