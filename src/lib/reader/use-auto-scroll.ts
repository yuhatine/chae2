'use client'

import { useEffect, useRef } from 'react'
import { useReaderStore, type AutoScrollState } from '@/state/reader'
import { usePreferencesStore } from '@/state/preferences'

export interface AutoScrollControls {
  state: AutoScrollState
  start: () => void
  pause: () => void
  resume: () => void
  stop: () => void
}

type Notice = 'manual' | 'end' | 'visibility'

/**
 * Auto-scroll runs an rAF loop scoped to the running state. The loop stops at
 * the end of the document, pauses on manual scrolling or tab hiding, and is
 * always cancelled on unmount or state change. Speed comes from the persisted
 * preference and updates the loop without restarting it.
 */
export function useAutoScroll(onNotice?: (message: Notice) => void): AutoScrollControls {
  const state = useReaderStore((store) => store.autoScroll)
  const setState = useReaderStore((store) => store.setAutoScroll)
  const speed = usePreferencesStore((store) => store.autoScrollSpeed)

  const speedRef = useRef(speed)
  const noticeRef = useRef(onNotice)
  const stateRef = useRef(state)

  useEffect(() => {
    speedRef.current = speed
  }, [speed])

  useEffect(() => {
    noticeRef.current = onNotice
  }, [onNotice])

  useEffect(() => {
    stateRef.current = state
  }, [state])

  useEffect(() => {
    if (state !== 'running') return

    let frame = 0
    let last: number | null = null

    const step = (timestamp: number) => {
      if (stateRef.current !== 'running') return
      if (last !== null) {
        const delta = Math.min(64, timestamp - last)
        window.scrollBy(0, (speedRef.current * delta) / 1000)
        const atEnd =
          window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 2
        if (atEnd) {
          setState('idle')
          noticeRef.current?.('end')
          return
        }
      }
      last = timestamp
      frame = requestAnimationFrame(step)
    }

    frame = requestAnimationFrame(step)

    const pauseOnce = (message: Notice) => {
      if (stateRef.current !== 'running') return
      setState('paused')
      noticeRef.current?.(message)
    }
    const onWheel = () => pauseOnce('manual')
    const onTouchStart = () => pauseOnce('manual')
    const onKeyDown = (event: KeyboardEvent) => {
      if (['PageUp', 'PageDown', 'ArrowUp', 'ArrowDown', 'Home', 'End'].includes(event.key)) {
        pauseOnce('manual')
      }
    }
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') pauseOnce('visibility')
    }

    window.addEventListener('wheel', onWheel, { passive: true })
    window.addEventListener('touchstart', onTouchStart, { passive: true })
    window.addEventListener('keydown', onKeyDown)
    document.addEventListener('visibilitychange', onVisibility)

    return () => {
      cancelAnimationFrame(frame)
      last = null
      window.removeEventListener('wheel', onWheel)
      window.removeEventListener('touchstart', onTouchStart)
      window.removeEventListener('keydown', onKeyDown)
      document.removeEventListener('visibilitychange', onVisibility)
    }
  }, [state, setState])

  return {
    state,
    start: () => setState('running'),
    pause: () => setState('paused'),
    resume: () => setState('running'),
    stop: () => setState('idle')
  }
}
