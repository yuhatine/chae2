'use client'

import { useEffect, type RefObject } from 'react'
import { MAX_ZOOM, MIN_ZOOM, useReaderStore } from '@/state/reader'

function touchDistance(touches: TouchList): number {
  const first = touches.item(0)
  const second = touches.item(1)
  if (!first || !second) return 0
  return Math.hypot(first.clientX - second.clientX, first.clientY - second.clientY)
}

/**
 * Opt-in pinch zoom. No listeners are attached while disabled, so normal
 * browser gestures stay untouched. When enabled, two-finger gestures inside
 * the reader surface adjust the reader zoom without affecting the rest of the
 * page or blocking assistive technology.
 */
export function usePinchZoom(enabled: boolean, surfaceRef: RefObject<HTMLElement | null>): void {
  useEffect(() => {
    if (!enabled) return
    const surface = surfaceRef.current
    if (!surface) return

    let pinching = false
    let startDistance = 0
    let startZoom = 1

    const onTouchStart = (event: TouchEvent) => {
      if (event.touches.length === 2) {
        pinching = true
        startDistance = touchDistance(event.touches)
        startZoom = useReaderStore.getState().zoom
      }
    }

    const onTouchMove = (event: TouchEvent) => {
      if (!pinching || event.touches.length !== 2) return
      event.preventDefault()
      const distance = touchDistance(event.touches)
      if (startDistance <= 0 || distance <= 0) return
      const ratio = distance / startDistance
      const next = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, startZoom * ratio))
      useReaderStore.getState().setZoom(Math.round(next * 100) / 100)
    }

    const onTouchEnd = (event: TouchEvent) => {
      if (event.touches.length < 2) {
        pinching = false
        startDistance = 0
      }
    }

    surface.addEventListener('touchstart', onTouchStart, { passive: true })
    surface.addEventListener('touchmove', onTouchMove, { passive: false })
    surface.addEventListener('touchend', onTouchEnd, { passive: true })
    surface.addEventListener('touchcancel', onTouchEnd, { passive: true })

    return () => {
      surface.removeEventListener('touchstart', onTouchStart)
      surface.removeEventListener('touchmove', onTouchMove)
      surface.removeEventListener('touchend', onTouchEnd)
      surface.removeEventListener('touchcancel', onTouchEnd)
    }
  }, [enabled, surfaceRef])
}
