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
