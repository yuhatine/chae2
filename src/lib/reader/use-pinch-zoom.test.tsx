import { renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import { useReaderStore } from '@/state/reader'
import { usePinchZoom } from './use-pinch-zoom'

function touchEvent(type: string, points: Array<[number, number]>): TouchEvent {
  const event = new Event(type, { cancelable: true }) as TouchEvent
  const touches = points.map(([clientX, clientY]) => ({ clientX, clientY }))
  Object.defineProperty(event, 'touches', {
    value: { length: touches.length, item: (index: number) => touches[index] ?? null }
  })
  return event
}

beforeEach(() => {
  useReaderStore.setState({ zoom: 1 })
})

describe('usePinchZoom', () => {
  it('does not attach gestures while disabled', () => {
    const surface = document.createElement('div')
    const ref = { current: surface }
    renderHook(() => usePinchZoom(false, ref))
    const move = touchEvent('touchmove', [
      [0, 0],
      [200, 0]
    ])
    surface.dispatchEvent(move)
    expect(move.defaultPrevented).toBe(false)
    expect(useReaderStore.getState().zoom).toBe(1)
  })

  it('zooms when enabled and clamps the scale', () => {
    const surface = document.createElement('div')
    const ref = { current: surface }
    renderHook(() => usePinchZoom(true, ref))

    surface.dispatchEvent(
      touchEvent('touchstart', [
        [0, 0],
        [100, 0]
      ])
    )
    const move = touchEvent('touchmove', [
      [0, 0],
      [200, 0]
    ])
    surface.dispatchEvent(move)
    expect(move.defaultPrevented).toBe(true)
    expect(useReaderStore.getState().zoom).toBeCloseTo(2)

    useReaderStore.setState({ zoom: 1 })
    surface.dispatchEvent(
      touchEvent('touchstart', [
        [0, 0],
        [100, 0]
      ])
    )
    surface.dispatchEvent(
      touchEvent('touchmove', [
        [0, 0],
        [2000, 0]
      ])
    )
    expect(useReaderStore.getState().zoom).toBeLessThanOrEqual(3)
  })
})
