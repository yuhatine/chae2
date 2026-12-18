'use client'

import { useEffect, useMemo, useSyncExternalStore } from 'react'
import type { ChapterImage } from '@/lib/api/contracts'
import type { PageStatus } from './image-src'

export type { PageStatus }

interface LoaderOptions {
  concurrency: number
  onLoaded?: (page: number) => void
}

/**
 * Page-load store kept outside React state so activation updates never call
 * setState from render or effects. One store exists per chapter, which drops
 * queued work automatically when the reader changes chapter or unmounts.
 */
class PageLoadStore {
  private statuses = new Map<number, PageStatus>()
  private active = new Set<number>()
  private queued: number[] = []
  private loaded = new Set<number>()
  private listeners = new Set<() => void>()
  private concurrency: number
  private onLoaded?: (page: number) => void

  constructor(images: ChapterImage[], concurrency: number) {
    this.concurrency = Math.max(1, concurrency)
    for (let i = 1; i <= images.length; i += 1) {
      this.statuses.set(i, 'idle')
    }
  }

  setOnLoaded(callback: ((page: number) => void) | undefined): void {
    this.onLoaded = callback
  }

  subscribe = (listener: () => void): (() => void) => {
    this.listeners.add(listener)
    return () => {
      this.listeners.delete(listener)
    }
  }

  getSnapshot = (): Map<number, PageStatus> => this.statuses

  private notify(): void {
    for (const listener of this.listeners) listener()
  }

  status(page: number): PageStatus {
    return this.statuses.get(page) ?? 'idle'
  }

  request = (page: number): void => {
    if (this.loaded.has(page) || this.active.has(page)) return
    if (this.queued.includes(page)) return
    this.queued.push(page)
    this.pump()
  }

  private pump(): void {
    while (this.active.size < this.concurrency && this.queued.length > 0) {
      const page = this.queued.shift()
      if (page === undefined) return
      if (this.loaded.has(page) || this.active.has(page)) continue
      this.active.add(page)
      this.statuses.set(page, 'loading')
    }
    this.notify()
  }

  markLoaded = (page: number): void => {
    this.loaded.add(page)
    this.active.delete(page)
    this.statuses.set(page, 'loaded')
    this.onLoaded?.(page)
    this.pump()
  }

  markError = (page: number): void => {
    this.active.delete(page)
    this.statuses.set(page, 'error')
    this.pump()
  }

  retry = (page: number): void => {
    this.loaded.delete(page)
    this.statuses.set(page, 'idle')
    this.request(page)
  }
}

/**
 * Bounded page-image activation queue. A page only receives its src after this
 * loader activates it, which caps concurrent downloads and lets the reader
 * prioritize the first visible page.
 */
export function usePageLoader(images: ChapterImage[], options: LoaderOptions): PageLoader {
  const { concurrency, onLoaded } = options
  const signature = images.map((image) => image.url).join('|')
  const store = useMemo(
    () => new PageLoadStore(images, concurrency),
    // The image URLs are the chapter identity: a new signature creates a fresh
    // store and discards any queued work from the previous chapter.
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [signature, concurrency]
  )

  useEffect(() => {
    store.setOnLoaded(onLoaded)
    return () => store.setOnLoaded(undefined)
  }, [store, onLoaded])

  const statuses = useSyncExternalStore(store.subscribe, store.getSnapshot, store.getSnapshot)

  return useMemo(
    () => ({
      status: (page: number) => statuses.get(page) ?? 'idle',
      request: store.request,
      retry: store.retry,
      markLoaded: store.markLoaded,
      markError: store.markError
    }),
    [store, statuses]
  )
}

export interface PageLoader {
  status: (page: number) => PageStatus
  request: (page: number) => void
  retry: (page: number) => void
  markLoaded: (page: number) => void
  markError: (page: number) => void
}
