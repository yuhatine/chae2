import { clientApi } from '@/lib/api/client'
import { useLibraryStore, type RefreshMode } from '@/state/library'
import { usePreferencesStore } from '@/state/preferences'
import { mapBounded } from '@/lib/async/map-bounded'

export const LAST_REFRESH_KEY = 'chae-library-last-refresh'
export const MAX_REFRESH_PER_CYCLE = 24
const CONCURRENCY = 2

let activeCycle: Promise<void> | null = null

function readLastRefresh(): number {
  try {
    const value = Number(window.localStorage.getItem(LAST_REFRESH_KEY))
    return Number.isFinite(value) ? value : 0
  } catch {
    return 0
  }
}

function writeLastRefresh(timestamp: number): void {
  try {
    window.localStorage.setItem(LAST_REFRESH_KEY, String(timestamp))
  } catch {
    // Storage failures must not block library refreshes.
  }
}

export function refreshIntervalMs(): number {
  return usePreferencesStore.getState().refreshIntervalMinutes * 60_000
}

export function nextRefreshTime(): number {
  return readLastRefresh() + refreshIntervalMs()
}

/**
 * Runs one bounded refresh cycle for saved series. Automatic cycles respect the
 * configured cooldown; manual cycles bypass it. Identical cycles are deduped so
 * route navigation or repeated renders cannot fan out requests.
 */
export function runLibraryRefresh({ manual = false }: { manual?: boolean } = {}): Promise<void> {
  if (activeCycle) return activeCycle

  activeCycle = (async () => {
    const library = useLibraryStore.getState()
    const preferences = usePreferencesStore.getState()
    if (!library.hydrated) {
      await library.hydrate()
    }
    if (!manual && !preferences.libraryAutoRefresh) {
      return
    }

    const last = readLastRefresh()
    const interval = refreshIntervalMs()
    if (!manual && last > 0 && Date.now() - last < interval) {
      useLibraryStore.getState().setRefresh({ nextAllowedAt: last + interval })
      return
    }

    if (typeof navigator !== 'undefined' && !navigator.onLine) {
      useLibraryStore.getState().setRefresh({ mode: 'offline', running: false, message: 'offline' })
      return
    }

    const records = Object.values(useLibraryStore.getState().records).sort((a, b) => {
      const aRecent = a.lastCheckedAt ?? a.addedAt
      const bRecent = b.lastCheckedAt ?? b.addedAt
      return bRecent - aRecent
    })

    if (records.length === 0) {
      useLibraryStore.getState().setRefresh({
        running: false,
        mode: 'ok',
        lastRunAt: Date.now(),
        updatedCount: 0,
        failedCount: 0,
        nextAllowedAt: Date.now() + interval,
        message: null
      })
      if (!manual) writeLastRefresh(Date.now())
      return
    }

    const batch = records.slice(0, MAX_REFRESH_PER_CYCLE)
    useLibraryStore.getState().setRefresh({
      running: true,
      mode: null,
      updatedCount: 0,
      failedCount: 0,
      message: null
    })

    let updated = 0
    let failed = 0
    let rateLimited = false
    let offline = false

    await mapBounded(batch, CONCURRENCY, async (record) => {
      if (rateLimited) return
      const result = await clientApi.detail(record.id, { signal: AbortSignal.timeout(12_000) })
      if (result.ok) {
        await useLibraryStore.getState().applyRefreshRecord(record.id, result.data)
        updated += 1
        return
      }

      failed += 1
      const kind = result.error.kind
      await useLibraryStore.getState().markChecked(record.id, kind)
      if (kind === 'rate_limited') {
        rateLimited = true
      } else if (kind === 'offline') {
        offline = true
      }
    })

    let mode: RefreshMode = 'ok'
    if (offline) {
      mode = 'offline'
    } else if (rateLimited) {
      mode = 'rate_limited'
    } else if (failed > 0) {
      mode = updated > 0 ? 'partial' : 'error'
    }

    const now = Date.now()
    if (!offline && !rateLimited && !(failed > 0 && updated === 0)) {
      writeLastRefresh(now)
    }
    useLibraryStore.getState().setRefresh({
      running: false,
      mode,
      lastRunAt: now,
      updatedCount: updated,
      failedCount: failed,
      nextAllowedAt: mode === 'rate_limited' ? now + 60_000 : now + interval,
      retryAfterSeconds: mode === 'rate_limited' ? 60 : null,
      message: mode
    })
  })().finally(() => {
    activeCycle = null
  })

  return activeCycle
}

export async function shouldAutoRefresh(): Promise<boolean> {
  const preferences = usePreferencesStore.getState()
  if (!preferences.libraryAutoRefresh) return false
  if (typeof navigator !== 'undefined' && !navigator.onLine) return false
  const last = readLastRefresh()
  return last === 0 || Date.now() - last >= refreshIntervalMs()
}
