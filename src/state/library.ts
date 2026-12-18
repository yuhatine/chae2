import { create } from 'zustand'
import type { Series } from '@/lib/api/contracts'
import {
  clearLibrary,
  deleteLibraryRecord,
  getLibraryRecords,
  isQuotaError,
  putLibraryRecord
} from '@/db/library'
import { normalizeStoredRecord, type LibraryRecordV1 } from '@/db/library-schema'
import { mergeRefreshRecord, seriesToLibraryRecord } from '@/lib/library/records'

export type RefreshMode = 'ok' | 'partial' | 'offline' | 'rate_limited' | 'error'

export interface RefreshStatus {
  running: boolean
  lastRunAt: number | null
  mode: RefreshMode | null
  updatedCount: number
  failedCount: number
  nextAllowedAt: number | null
  retryAfterSeconds: number | null
  message: string | null
}

export interface LibraryStore {
  records: Record<string, LibraryRecordV1>
  hydrated: boolean
  quotaExceeded: boolean
  refresh: RefreshStatus
  hydrate: () => Promise<void>
  save: (series: Series) => Promise<boolean>
  remove: (id: string) => Promise<void>
  markSeen: (id: string) => Promise<void>
  markSeenChapter: (id: string, chapterId: string) => Promise<void>
  applyRefreshRecord: (id: string, series: Series) => Promise<void>
  markChecked: (id: string, error: string | null) => Promise<void>
  replaceAll: (records: LibraryRecordV1[]) => Promise<void>
  reset: () => Promise<void>
  setRefresh: (patch: Partial<RefreshStatus>) => void
  setQuotaExceeded: (value: boolean) => void
}

const EMPTY_REFRESH: RefreshStatus = {
  running: false,
  lastRunAt: null,
  mode: null,
  updatedCount: 0,
  failedCount: 0,
  nextAllowedAt: null,
  retryAfterSeconds: null,
  message: null
}

export const useLibraryStore = create<LibraryStore>((set, get) => ({
  records: {},
  hydrated: false,
  quotaExceeded: false,
  refresh: EMPTY_REFRESH,

  hydrate: async () => {
    if (get().hydrated) return
    const records: Record<string, LibraryRecordV1> = {}
    const loaded = await getLibraryRecords()
    for (const record of loaded) {
      records[record.id] = record
    }
    set({ records, hydrated: true })
  },

  save: async (series) => {
    const record = seriesToLibraryRecord(series)
    try {
      await putLibraryRecord(record)
      set((state) => ({ records: { ...state.records, [record.id]: record }, quotaExceeded: false }))
      return true
    } catch (error) {
      set({ quotaExceeded: isQuotaError(error) })
      return false
    }
  },

  remove: async (id) => {
    await deleteLibraryRecord(id)
    set((state) => {
      const next = { ...state.records }
      delete next[id]
      return { records: next }
    })
  },

  markSeen: async (id) => {
    const existing = get().records[id]
    if (!existing) return
    const seenChapterId = existing.latestChapter?.id ?? existing.seenChapterId
    const record: LibraryRecordV1 = { ...existing, seenChapterId, hasNewChapter: false }
    await putLibraryRecord(record)
    set((state) => ({ records: { ...state.records, [id]: record } }))
  },

  markSeenChapter: async (id, chapterId) => {
    const existing = get().records[id]
    if (!existing) return
    const clearsBadge = existing.latestChapter?.id === chapterId
    const record: LibraryRecordV1 = {
      ...existing,
      seenChapterId: clearsBadge ? chapterId : existing.seenChapterId,
      hasNewChapter: clearsBadge ? false : existing.hasNewChapter
    }
    await putLibraryRecord(record)
    set((state) => ({ records: { ...state.records, [id]: record } }))
  },

  applyRefreshRecord: async (id, series) => {
    const existing = get().records[id]
    if (!existing) return
    const record = mergeRefreshRecord(existing, series)
    await putLibraryRecord(record)
    set((state) => ({ records: { ...state.records, [id]: record } }))
  },

  markChecked: async (id, error) => {
    const existing = get().records[id]
    if (!existing) return
    const record: LibraryRecordV1 = {
      ...existing,
      lastCheckedAt: Date.now(),
      lastError: error
    }
    await putLibraryRecord(record)
    set((state) => ({ records: { ...state.records, [id]: record } }))
  },

  replaceAll: async (records) => {
    await clearLibrary()
    const next: Record<string, LibraryRecordV1> = {}
    for (const record of records) {
      const normalized = normalizeStoredRecord(record)
      if (normalized) {
        await putLibraryRecord(normalized)
        next[normalized.id] = normalized
      }
    }
    set({ records: next, quotaExceeded: false })
  },

  reset: async () => {
    await clearLibrary()
    set({ records: {}, quotaExceeded: false })
  },

  setRefresh: (patch) => set((state) => ({ refresh: { ...state.refresh, ...patch } })),
  setQuotaExceeded: (value) => set({ quotaExceeded: value })
}))

export function sortLibraryRecords(records: Record<string, LibraryRecordV1>): LibraryRecordV1[] {
  return Object.values(records).sort((a, b) => {
    const aRead = a.hasNewChapter ? 1 : 0
    const bRead = b.hasNewChapter ? 1 : 0
    if (aRead !== bRead) return bRead - aRead
    return b.updatedAt - a.updatedAt
  })
}
