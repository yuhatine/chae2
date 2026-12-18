import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import type { ChapterImage } from '@/lib/api/contracts'
import { usePageLoader } from './use-page-loader'

function images(count: number): ChapterImage[] {
  return Array.from({ length: count }, (_, index) => ({
    page: index + 1,
    url: `/cdn-img/proxy/${String.fromCharCode(65 + index).repeat(43)}`
  }))
}

describe('usePageLoader', () => {
  it('activates pages in order without exceeding the concurrency bound', () => {
    const { result } = renderHook(() => usePageLoader(images(4), { concurrency: 2 }))
    expect(result.current.status(1)).toBe('idle')

    act(() => result.current.request(1))
    act(() => result.current.request(2))
    act(() => result.current.request(3))
    expect(result.current.status(1)).toBe('loading')
    expect(result.current.status(2)).toBe('loading')
    expect(result.current.status(3)).toBe('idle')

    act(() => result.current.markLoaded(1))
    expect(result.current.status(1)).toBe('loaded')
    expect(result.current.status(3)).toBe('loading')
    expect(result.current.status(2)).toBe('loading')
  })

  it('does not duplicate activation requests', () => {
    const { result } = renderHook(() => usePageLoader(images(2), { concurrency: 2 }))
    act(() => result.current.request(1))
    act(() => result.current.request(1))
    act(() => result.current.markLoaded(1))
    act(() => result.current.request(1))
    expect(result.current.status(1)).toBe('loaded')
  })

  it('supports retrying failed pages', () => {
    const { result } = renderHook(() => usePageLoader(images(1), { concurrency: 1 }))
    act(() => result.current.request(1))
    act(() => result.current.markError(1))
    expect(result.current.status(1)).toBe('error')
    act(() => result.current.retry(1))
    expect(result.current.status(1)).toBe('loading')
  })

  it('prefetches through the onLoaded callback only when requested', () => {
    let loader: ReturnType<typeof usePageLoader> | null = null
    const prefetch = vi.fn((page: number) => loader?.request(page + 1))
    const { result } = renderHook(() => {
      const current = usePageLoader(images(5), {
        concurrency: 1,
        onLoaded: (page) => prefetch(page)
      })
      loader = current
      return current
    })

    act(() => result.current.request(1))
    act(() => result.current.markLoaded(1))
    expect(prefetch).toHaveBeenCalledWith(1)
    expect(result.current.status(2)).toBe('loading')
    expect(result.current.status(3)).toBe('idle')
  })

  it('creates a fresh store when the chapter images change', () => {
    const { result, rerender } = renderHook(
      ({ data }: { data: ChapterImage[] }) => usePageLoader(data, { concurrency: 1 }),
      { initialProps: { data: images(3) } }
    )
    act(() => result.current.request(1))
    act(() => result.current.markLoaded(1))
    expect(result.current.status(1)).toBe('loaded')

    rerender({
      data: images(3).map((image, index) => ({
        ...image,
        url: `/cdn-img/proxy/${'Z'.repeat(43)}-${index}`
      }))
    })
    expect(result.current.status(1)).toBe('idle')
  })
})
