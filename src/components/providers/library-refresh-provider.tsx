'use client'

import { useEffect, useRef } from 'react'
import { useLibraryStore } from '@/state/library'
import { usePreferencesStore } from '@/state/preferences'
import { runLibraryRefresh, shouldAutoRefresh } from '@/lib/library/refresh'

const HIDDEN_THRESHOLD_MS = 5 * 60_000

/**
 * Runs at most one background library refresh when Chae opens, and again after
 * a long hidden period or a reconnect. The refresh module dedupes cycles and
 * enforces the configured interval, so navigation cannot trigger extra work.
 */
export function LibraryRefreshProvider() {
  const hydrated = usePreferencesStore((state) => state.hydrated)
  const libraryHydrated = useLibraryStore((state) => state.hydrated)
  const started = useRef(false)
  const hiddenAt = useRef<number | null>(null)

  useEffect(() => {
    if (started.current) return
    started.current = true
    void useLibraryStore.getState().hydrate()
  }, [])

  useEffect(() => {
    if (!hydrated || !libraryHydrated) return
    let cancelled = false
    const run = async () => {
      if (cancelled) return
      if (await shouldAutoRefresh()) {
        void runLibraryRefresh()
      }
    }
    const timer = window.setTimeout(() => {
      void run()
    }, 400)
    return () => {
      cancelled = true
      window.clearTimeout(timer)
    }
  }, [hydrated, libraryHydrated])

  useEffect(() => {
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') {
        hiddenAt.current = Date.now()
        return
      }
      const hiddenFor = hiddenAt.current ? Date.now() - hiddenAt.current : 0
      hiddenAt.current = null
      if (hiddenFor >= HIDDEN_THRESHOLD_MS) {
        void shouldAutoRefresh().then((should) => {
          if (should) void runLibraryRefresh()
        })
      }
    }

    const onOnline = () => {
      void shouldAutoRefresh().then((should) => {
        if (should) void runLibraryRefresh()
      })
    }

    document.addEventListener('visibilitychange', onVisibility)
    window.addEventListener('online', onOnline)
    return () => {
      document.removeEventListener('visibilitychange', onVisibility)
      window.removeEventListener('online', onOnline)
    }
  }, [])

  return null
}
