import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useReaderStore } from '@/state/reader'
import { usePreferencesStore } from '@/state/preferences'
import { useAutoScroll } from './use-auto-scroll'

let frameCallback: FrameRequestCallback | null = null

beforeEach(() => {
  useReaderStore.setState({ autoScroll: 'idle' })
  usePreferencesStore.setState({ autoScrollSpeed: 100 })
  frameCallback = null
  vi.spyOn(window, 'requestAnimationFrame').mockImplementation((callback) => {
    frameCallback = callback
    return 1
  })
  vi.spyOn(window, 'cancelAnimationFrame').mockImplementation(() => undefined)
  vi.spyOn(window, 'scrollBy').mockImplementation(() => undefined)
  Object.defineProperty(document.documentElement, 'scrollHeight', {
    value: 10000,
    configurable: true
  })
})

function runFrame(timestamp: number) {
  const callback = frameCallback
  frameCallback = null
  if (callback) callback(timestamp)
}

describe('useAutoScroll', () => {
  it('starts, scrolls at the configured speed, and cleans up', () => {
    const onNotice = vi.fn()
    const { result, unmount } = renderHook(() => useAutoScroll(onNotice))

    act(() => result.current.start())
    expect(result.current.state).toBe('running')

    act(() => runFrame(100))
    act(() => runFrame(150))
    expect(window.scrollBy).toHaveBeenCalledWith(0, 5)

    act(() => result.current.pause())
    expect(result.current.state).toBe('paused')
    expect(onNotice).not.toHaveBeenCalled()

    unmount()
    expect(window.cancelAnimationFrame).toHaveBeenCalled()
  })

  it('pauses when the reader scrolls manually', () => {
    const onNotice = vi.fn()
    const { result } = renderHook(() => useAutoScroll(onNotice))
    act(() => result.current.start())
    act(() => {
      window.dispatchEvent(new Event('wheel'))
    })
    expect(result.current.state).toBe('paused')
    expect(onNotice).toHaveBeenCalledWith('manual')
  })

  it('stops at the end of the chapter', () => {
    Object.defineProperty(document.documentElement, 'scrollHeight', {
      value: 10,
      configurable: true
    })
    const onNotice = vi.fn()
    const { result } = renderHook(() => useAutoScroll(onNotice))
    act(() => result.current.start())
    act(() => runFrame(100))
    act(() => runFrame(200))
    expect(result.current.state).toBe('idle')
    expect(onNotice).toHaveBeenCalledWith('end')
  })

  it('does not start automatically on mount', () => {
    const { result } = renderHook(() => useAutoScroll())
    expect(result.current.state).toBe('idle')
    expect(window.requestAnimationFrame).not.toHaveBeenCalled()
  })

  it('uses the latest speed without restarting the loop', () => {
    const { result } = renderHook(() => useAutoScroll())
    act(() => result.current.start())
    act(() => runFrame(100))
    act(() => usePreferencesStore.setState({ autoScrollSpeed: 200 }))
    act(() => runFrame(150))
    expect(window.scrollBy).toHaveBeenCalledWith(0, 10)
  })
})
