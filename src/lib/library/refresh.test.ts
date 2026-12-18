import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useLibraryStore, type RefreshStatus } from '@/state/library'
import { usePreferencesStore } from '@/state/preferences'
import { LAST_REFRESH_KEY, runLibraryRefresh } from './refresh'
import type { Series } from '@/lib/api/contracts'

const mocks = vi.hoisted(() => ({
  detail: vi.fn(),
  put: vi.fn(async () => undefined),
  remove: vi.fn(async () => undefined),
  clear: vi.fn(async () => undefined),
  getAll: vi.fn(async () => [])
}))

vi.mock('@/lib/api/client', () => ({
  clientApi: { detail: mocks.detail }
}))

vi.mock('@/db/library', () => ({
  getLibraryRecords: mocks.getAll,
  putLibraryRecord: mocks.put,
  deleteLibraryRecord: mocks.remove,
  clearLibrary: mocks.clear,
  isQuotaError: () => false
}))

function series(id: string, latestId = 'chapter-1', latestNumber = 1): Series {
  return {
    id,
    title: `Series ${id}`,
    cover: `/cdn-img/proxy/${'A'.repeat(43)}`,
    latestChapter: { id: latestId, number: latestNumber, url: '/chapters/x' },
    genres: [],
    themes: [],
    subformats: [],
    authors: [],
    artists: []
  } as Series
}

const emptyRefresh: RefreshStatus = {
  running: false,
  lastRunAt: null,
  mode: null,
  updatedCount: 0,
  failedCount: 0,
  nextAllowedAt: null,
  retryAfterSeconds: null,
  message: null
}

function seedRecords(ids: string[]) {
  const records: Record<string, ReturnType<typeof recordFor>> = {}
  for (const id of ids) records[id] = recordFor(id)
  useLibraryStore.setState({ records, hydrated: true, refresh: emptyRefresh, quotaExceeded: false })
}

function recordFor(id: string, latestId = 'chapter-1') {
  return {
    id,
    title: `Series ${id}`,
    cover: null,
    format: null,
    status: null,
    latestChapter: { id: latestId, number: '1', releasedAt: null },
    totalChapters: null,
    addedAt: 1000,
    updatedAt: 1000,
    lastCheckedAt: null,
    seenChapterId: latestId,
    hasNewChapter: false,
    lastError: null
  }
}

beforeEach(() => {
  vi.clearAllMocks()
  window.localStorage.clear()
  usePreferencesStore.setState({
    dataSaver: false,
    libraryAutoRefresh: true,
    refreshIntervalMinutes: 60
  })
  useLibraryStore.setState({
    records: {},
    hydrated: true,
    refresh: emptyRefresh,
    quotaExceeded: false
  })
  Object.defineProperty(navigator, 'onLine', { value: true, configurable: true })
})

describe('library background refresh', () => {
  it('dedupes concurrent cycles and respects the concurrency bound', async () => {
    seedRecords(['a', 'b', 'c', 'd', 'e', 'f'])
    let active = 0
    let maxActive = 0
    mocks.detail.mockImplementation(async (id: string) => {
      active += 1
      maxActive = Math.max(maxActive, active)
      await new Promise((resolve) => setTimeout(resolve, 10))
      active -= 1
      return { ok: true, data: series(id) }
    })

    const first = runLibraryRefresh({ manual: true })
    const second = runLibraryRefresh({ manual: true })
    expect(second).toBe(first)
    await first

    expect(maxActive).toBeLessThanOrEqual(2)
    expect(mocks.detail).toHaveBeenCalledTimes(6)
    const state = useLibraryStore.getState()
    expect(state.refresh.mode).toBe('ok')
    expect(state.refresh.updatedCount).toBe(6)
    expect(state.refresh.running).toBe(false)
  })

  it('isolates failures, keeps saved records, and flags new chapters', async () => {
    seedRecords(['a', 'b'])
    mocks.detail.mockImplementation(async (id: string) => {
      if (id === 'a') {
        return { ok: true, data: series('a', 'chapter-2', 2) }
      }
      return { ok: false, error: { kind: 'upstream', code: 'upstream_error', status: 502 } }
    })

    await runLibraryRefresh({ manual: true })
    const state = useLibraryStore.getState()
    expect(state.refresh.mode).toBe('partial')
    expect(state.refresh.updatedCount).toBe(1)
    expect(state.refresh.failedCount).toBe(1)
    expect(state.records.a?.hasNewChapter).toBe(true)
    expect(state.records.a?.latestChapter?.id).toBe('chapter-2')
    expect(state.records.b?.title).toBe('Series b')
    expect(state.records.b?.lastError).toBe('upstream')
    expect(state.records.b?.latestChapter?.id).toBe('chapter-1')
  })

  it('stops early on rate limiting and does not advance the cooldown', async () => {
    seedRecords(Array.from({ length: 10 }, (_, index) => `id-${index}`))
    mocks.detail.mockResolvedValue({
      ok: false,
      error: { kind: 'rate_limited', code: 'rate_limited', status: 429, retryAfterSeconds: 30 }
    })

    await runLibraryRefresh({ manual: true })
    const state = useLibraryStore.getState()
    expect(state.refresh.mode).toBe('rate_limited')
    expect(state.refresh.retryAfterSeconds).toBe(60)
    expect(mocks.detail.mock.calls.length).toBeLessThan(10)
    expect(window.localStorage.getItem(LAST_REFRESH_KEY)).toBeNull()
    expect(Object.keys(state.records)).toHaveLength(10)
  })

  it('skips automatic refresh inside the interval and allows manual refresh', async () => {
    seedRecords(['a'])
    window.localStorage.setItem(LAST_REFRESH_KEY, String(Date.now()))
    mocks.detail.mockResolvedValue({ ok: true, data: series('a') })

    await runLibraryRefresh()
    expect(mocks.detail).not.toHaveBeenCalled()

    await runLibraryRefresh({ manual: true })
    expect(mocks.detail).toHaveBeenCalledTimes(1)
  })

  it('respects the auto refresh toggle', async () => {
    seedRecords(['a'])
    usePreferencesStore.setState({ libraryAutoRefresh: false })
    mocks.detail.mockResolvedValue({ ok: true, data: series('a') })
    await runLibraryRefresh()
    expect(mocks.detail).not.toHaveBeenCalled()
  })

  it('handles offline sessions without touching saved data', async () => {
    seedRecords(['a'])
    Object.defineProperty(navigator, 'onLine', { value: false, configurable: true })
    await runLibraryRefresh({ manual: true })
    expect(useLibraryStore.getState().refresh.mode).toBe('offline')
    expect(useLibraryStore.getState().records.a?.title).toBe('Series a')
    expect(mocks.detail).not.toHaveBeenCalled()
  })

  it('handles an empty library without requests', async () => {
    await runLibraryRefresh({ manual: true })
    expect(mocks.detail).not.toHaveBeenCalled()
    expect(useLibraryStore.getState().refresh.mode).toBe('ok')
  })
})
