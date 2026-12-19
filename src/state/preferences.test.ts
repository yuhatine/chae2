import { describe, expect, it } from 'vitest'
import { DEFAULT_PREFERENCES, effectivePrefetch, normalizePreferences } from '@/state/preferences'

describe('normalizePreferences', () => {
  it('fills missing fields with conservative defaults', () => {
    expect(normalizePreferences({})).toEqual(DEFAULT_PREFERENCES)
    expect(normalizePreferences(null)).toEqual(DEFAULT_PREFERENCES)
    expect(normalizePreferences('junk')).toEqual(DEFAULT_PREFERENCES)
  })

  it('migrates legacy data and clamps or rejects invalid values', () => {
    const legacy = {
      theme: 'dark',
      dataSaver: true,
      prefetch: 'lots',
      autoScrollSpeed: 5000,
      readerLayout: 'horizontal',
      refreshIntervalMinutes: 20
    }
    const result = normalizePreferences(legacy)
    expect(result.theme).toBe('dark')
    expect(result.dataSaver).toBe(true)
    expect(result.prefetch).toBe(DEFAULT_PREFERENCES.prefetch)
    expect(result.autoScrollSpeed).toBe(240)
    expect(result.readerLayout).toBe(DEFAULT_PREFERENCES.readerLayout)
    expect(result.refreshIntervalMinutes).toBe(DEFAULT_PREFERENCES.refreshIntervalMinutes)
  })

  it('defaults to Monochrome and migrates older payloads', () => {
    expect(DEFAULT_PREFERENCES.visualStyle).toBe('monochrome')
    expect(normalizePreferences({}).visualStyle).toBe('monochrome')

    const legacyV1 = {
      theme: 'dark',
      surface: 'ink',
      textScale: 112.5,
      readerLayout: 'paged',
      dataSaver: true
    }
    const migrated = normalizePreferences(legacyV1)
    expect(migrated.visualStyle).toBe('monochrome')
    expect(migrated.theme).toBe('dark')
    expect(migrated.surface).toBe('ink')
    expect(migrated.textScale).toBe(112.5)
    expect(migrated.readerLayout).toBe('paged')
    expect(migrated.dataSaver).toBe(true)

    expect(normalizePreferences({ visualStyle: 'neobrutalism' }).visualStyle).toBe('neobrutalism')
    expect(normalizePreferences({ visualStyle: 'unknown' }).visualStyle).toBe('monochrome')
  })

  it('keeps data-safe defaults', () => {
    expect(DEFAULT_PREFERENCES.pinchZoom).toBe(false)
    expect(DEFAULT_PREFERENCES.dataSaver).toBe(false)
    expect(DEFAULT_PREFERENCES.prefetch).toBe(1)
    expect(DEFAULT_PREFERENCES.libraryAutoRefresh).toBe(true)
  })
})

describe('effectivePrefetch', () => {
  it('disables prefetch entirely when Data Saver is on', () => {
    expect(effectivePrefetch(true, 3)).toBe(0)
    expect(effectivePrefetch(false, 3)).toBe(3)
  })
})
