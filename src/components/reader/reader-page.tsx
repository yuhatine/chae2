'use client'

import { useEffect, useRef, useState } from 'react'
import { useTranslations } from 'next-intl'
import type { ChapterImage } from '@/lib/api/contracts'
import { resolveImageSrc, type PageStatus } from '@/lib/reader/image-src'
import { cn } from '@/lib/utils'

interface VerticalPageProps {
  image: ChapterImage
  status: PageStatus
  dataSaver: boolean
  priority?: boolean
  loadMarginPx: number
  onRequest: (page: number) => void
  onVisible: (page: number) => void
  onLoad: (page: number) => void
  onError: (page: number) => void
  onRetry: (page: number) => void
}

export function VerticalReaderPage({
  image,
  status,
  dataSaver,
  priority,
  loadMarginPx,
  onRequest,
  onVisible,
  onLoad,
  onError,
  onRetry
}: VerticalPageProps) {
  const t = useTranslations('reader')
  const containerRef = useRef<HTMLDivElement>(null)

  // Prefetch a bounded distance below the viewport instead of chaining
  // speculative loads through the whole chapter.
  useEffect(() => {
    const node = containerRef.current
    if (!node) return
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) onRequest(image.page)
        }
      },
      { rootMargin: `0px 0px ${Math.max(0, loadMarginPx)}px 0px` }
    )
    observer.observe(node)
    return () => observer.disconnect()
  }, [image.page, loadMarginPx, onRequest])

  useEffect(() => {
    const node = containerRef.current
    if (!node || !onVisible) return
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            onVisible(image.page)
          }
        }
      },
      { rootMargin: '-45% 0px -45% 0px' }
    )
    observer.observe(node)
    return () => observer.disconnect()
  }, [image.page, onVisible])

  const ratio =
    image.width && image.height && image.width > 0 && image.height > 0
      ? `${image.width} / ${image.height}`
      : '3 / 4'

  const src = resolveImageSrc(image, dataSaver)

  return (
    <div
      id={`page-${image.page}`}
      ref={containerRef}
      className="relative mx-auto w-full"
      style={{ aspectRatio: ratio, scrollMarginTop: '4.5rem' }}
    >
      {status === 'error' ? (
        <div className="flex h-full flex-col items-center justify-center gap-3 rounded-sm border border-border bg-surface-alt px-4 text-center">
          <p className="text-sm text-muted-foreground">{t('pageError')}</p>
          <button
            type="button"
            onClick={() => onRetry(image.page)}
            className="inline-flex min-h-10 items-center rounded-sm border border-border-strong bg-surface px-4 text-sm font-medium"
          >
            {t('pageRetry')}
          </button>
        </div>
      ) : status === 'idle' ? (
        <div className="skeleton flex h-full w-full items-end justify-center p-3">
          <span className="tabular rounded-xs bg-background/80 px-2 py-0.5 text-xs text-foreground">
            {t('pageLabel', { page: image.page })}
          </span>
        </div>
      ) : src ? (
        <img
          src={src}
          alt={t('pageLabel', { page: image.page })}
          width={image.width ?? undefined}
          height={image.height ?? undefined}
          loading={priority ? 'eager' : 'lazy'}
          fetchPriority={priority ? 'high' : 'auto'}
          decoding="async"
          onLoad={() => onLoad(image.page)}
          onError={() => onError(image.page)}
          className="h-full w-full object-contain"
        />
      ) : (
        <div className="flex h-full items-center justify-center rounded-sm border border-border bg-surface-alt text-sm text-muted-foreground">
          {t('pageError')}
        </div>
      )}
    </div>
  )
}

interface PagedPageProps {
  image: ChapterImage
  dataSaver: boolean
  fit: 'width' | 'height'
  zoom: number
  onLoad: (page: number) => void
  onError: (page: number) => void
}

export function PagedReaderPage({ image, dataSaver, fit, zoom, onLoad, onError }: PagedPageProps) {
  const t = useTranslations('reader')
  const [failed, setFailed] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const src = resolveImageSrc(image, dataSaver)

  if (failed) {
    return (
      <div className="flex h-full flex-col items-center justify-center gap-3 text-center">
        <p className="text-sm text-muted-foreground">{t('pageError')}</p>
        <button
          type="button"
          onClick={() => {
            setFailed(false)
            setAttempt((value) => value + 1)
          }}
          className="inline-flex min-h-10 items-center rounded-sm border border-border-strong bg-surface px-4 text-sm font-medium"
        >
          {t('pageRetry')}
        </button>
      </div>
    )
  }
  if (!src) {
    return (
      <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
        {t('pageError')}
      </div>
    )
  }

  return (
    <div className="mx-auto h-full w-full">
      <img
        key={attempt}
        src={src}
        alt={t('pageLabel', { page: image.page })}
        width={image.width ?? undefined}
        height={image.height ?? undefined}
        loading="eager"
        fetchPriority="high"
        decoding="async"
        onLoad={() => onLoad(image.page)}
        onError={() => {
          setFailed(true)
          onError(image.page)
        }}
        style={
          fit === 'height'
            ? { maxHeight: `calc((100vh - 7rem) * ${zoom})`, maxWidth: 'none', width: 'auto' }
            : { width: `calc(min(100%, 60rem) * ${zoom})`, maxWidth: 'none', height: 'auto' }
        }
        className={cn('mx-auto h-auto object-contain', zoom > 1 && 'cursor-zoom-out')}
      />
    </div>
  )
}
