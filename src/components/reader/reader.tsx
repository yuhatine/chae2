'use client'

import { useCallback, useEffect, useMemo, useRef, useState, type CSSProperties } from 'react'
import { useTranslations } from 'next-intl'
import { useRouter } from '@/i18n/navigation'
import type { Chapter, Series } from '@/lib/api/contracts'
import { usePreferencesStore, effectivePrefetch } from '@/state/preferences'
import { useReaderStore, ZOOM_STEP } from '@/state/reader'
import { useLibraryStore } from '@/state/library'
import { getProgress, saveProgress, type ReadingProgress } from '@/db/progress'
import { chapterNumberText } from '@/lib/library/records'
import { usePageLoader } from '@/lib/reader/use-page-loader'
import { useAutoScroll } from '@/lib/reader/use-auto-scroll'
import { usePinchZoom } from '@/lib/reader/use-pinch-zoom'
import { resolveImageSrc } from '@/lib/reader/image-src'
import { ReaderToolbar } from './reader-toolbar'
import { ReaderControls } from './reader-controls'
import { ReaderShortcuts } from './reader-shortcuts'
import { PagedReaderPage, VerticalReaderPage } from './reader-page'
import { Button } from '@/components/ui/button'

interface ReaderScreenProps {
  series: Pick<Series, 'id' | 'title'>
  chapter: Chapter
}

export function ReaderScreen({ series, chapter }: ReaderScreenProps) {
  const t = useTranslations('reader')
  const router = useRouter()
  const surfaceRef = useRef<HTMLDivElement>(null)

  const hydrated = usePreferencesStore((state) => state.hydrated)
  const readerLayoutPref = usePreferencesStore((state) => state.readerLayout)
  const directionPref = usePreferencesStore((state) => state.readerDirection)
  const fitPref = usePreferencesStore((state) => state.pageFit)
  const dataSaver = usePreferencesStore((state) => state.dataSaver)
  const prefetchPref = usePreferencesStore((state) => state.prefetch)
  const pinchZoom = usePreferencesStore((state) => state.pinchZoom)

  const layout = useReaderStore((state) => state.layout)
  const direction = useReaderStore((state) => state.direction)
  const fit = useReaderStore((state) => state.fit)
  const zoom = useReaderStore((state) => state.zoom)
  const currentPage = useReaderStore((state) => state.currentPage)

  const [controlsOpen, setControlsOpen] = useState(false)
  const [helpOpen, setHelpOpen] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const [resume, setResume] = useState<ReadingProgress | null>(null)
  const [resumeDismissed, setResumeDismissed] = useState(false)
  const [progressLoaded, setProgressLoaded] = useState(false)

  const images = chapter.images
  const totalPages = Math.max(images.length, chapter.pageCount)
  const vertical = layout === 'vertical'
  const prefetch = effectivePrefetch(dataSaver, prefetchPref)
  const concurrency = dataSaver ? 1 : 3

  const onNotice = useCallback(
    (kind: 'manual' | 'end' | 'visibility') => {
      setNotice(kind === 'end' ? t('autoScrollStopped') : t('autoScrollPaused'))
    },
    [t]
  )
  const auto = useAutoScroll(onNotice)

  useEffect(() => {
    if (!notice) return
    const timer = window.setTimeout(() => setNotice(null), 4000)
    return () => window.clearTimeout(timer)
  }, [notice])

  // Session state follows persisted preferences after hydration.
  useEffect(() => {
    if (!hydrated) return
    const state = useReaderStore.getState()
    state.setLayout(readerLayoutPref)
    state.setDirection(directionPref)
    state.setFit(fitPref)
  }, [hydrated, readerLayoutPref, directionPref, fitPref])

  const requestRef = useRef<((page: number) => void) | null>(null)
  const handlePageLoaded = useCallback(
    (page: number) => {
      if (prefetch <= 0) return
      for (let offset = 1; offset <= prefetch; offset += 1) {
        requestRef.current?.(page + offset)
      }
    },
    [prefetch]
  )

  const loader = usePageLoader(images, { concurrency, onLoaded: handlePageLoaded })
  useEffect(() => {
    requestRef.current = loader.request
  }, [loader.request])

  // Chapter initialization: load saved progress and clear the library's
  // new-chapter badge when this is the latest chapter. The screen is keyed by
  // chapter in the route, so session state starts at page one on navigation.
  useEffect(() => {
    useReaderStore.getState().setCurrentPage(1)
    void getProgress(chapter.id).then((saved) => {
      if (saved && saved.page > 1 && saved.page <= totalPages) {
        setResume(saved)
      }
      setProgressLoaded(true)
    })
    void useLibraryStore.getState().markSeenChapter(series.id, chapter.id)
  }, [chapter.id, totalPages, series.id])

  // First page wins; remaining pages load through the bounded loader as the
  // reader scrolls (vertical) or as the current page advances (paged prefetch).
  const request = loader.request
  useEffect(() => {
    if (!vertical) return
    request(1)
    for (let offset = 1; offset <= prefetch; offset += 1) {
      request(1 + offset)
    }
  }, [vertical, prefetch, request, chapter.id])

  const onVisiblePage = useCallback(
    (page: number) => {
      useReaderStore.getState().setCurrentPage(page)
      if (vertical) {
        request(page)
      }
    },
    [request, vertical]
  )

  // Paged mode prefetches the next pages outside the React tree so only the
  // current page is rendered. Data Saver disables this entirely.
  useEffect(() => {
    if (vertical || prefetch <= 0) return
    for (let offset = 1; offset <= prefetch; offset += 1) {
      const next = images[currentPage + offset - 1]
      if (!next) break
      const src = resolveImageSrc(next, dataSaver)
      if (src) {
        const preloader = new Image()
        preloader.src = src
      }
    }
  }, [vertical, prefetch, currentPage, images, dataSaver])

  const currentPageRef = useRef(currentPage)
  const totalRef = useRef(totalPages)
  const canPersist = progressLoaded && (!resume || resumeDismissed)
  const canPersistRef = useRef(canPersist)

  useEffect(() => {
    currentPageRef.current = currentPage
  }, [currentPage])

  useEffect(() => {
    totalRef.current = totalPages
  }, [totalPages])

  useEffect(() => {
    canPersistRef.current = canPersist
  }, [canPersist])

  // Stop auto-scroll when the layout no longer scrolls natively.
  useEffect(() => {
    if (!vertical) {
      useReaderStore.getState().setAutoScroll('idle')
    }
  }, [vertical])

  // Debounced progress persistence.
  useEffect(() => {
    if (!canPersist || currentPage < 1 || totalPages < 1) return
    const timer = window.setTimeout(() => {
      void saveProgress({
        chapterId: chapter.id,
        seriesId: series.id,
        chapterNumber: chapterNumberText(chapter.number),
        page: currentPage,
        totalPages,
        updatedAt: Date.now()
      })
    }, 400)
    return () => window.clearTimeout(timer)
  }, [canPersist, currentPage, totalPages, chapter.id, chapter.number, series.id])

  // Flush the latest position when the reader unmounts or changes chapter.
  useEffect(() => {
    return () => {
      if (!canPersistRef.current) return
      void saveProgress({
        chapterId: chapter.id,
        seriesId: series.id,
        chapterNumber: chapterNumberText(chapter.number),
        page: currentPageRef.current,
        totalPages: totalRef.current,
        updatedAt: Date.now()
      })
    }
  }, [chapter.id, chapter.number, series.id])

  const jumpToPage = useCallback(
    (page: number) => {
      if (vertical) {
        document
          .getElementById(`page-${page}`)
          ?.scrollIntoView({ behavior: 'auto', block: 'start' })
      } else {
        useReaderStore.getState().setCurrentPage(page)
      }
    },
    [vertical]
  )

  const goToNextPage = useCallback(() => {
    const state = useReaderStore.getState()
    if (state.currentPage < totalPages) {
      state.setCurrentPage(state.currentPage + 1)
    } else if (chapter.next) {
      router.push(`/reader/${series.id}/${chapter.next.id}`)
    }
  }, [chapter.next, totalPages, router, series.id])

  const goToPreviousPage = useCallback(() => {
    const state = useReaderStore.getState()
    if (state.currentPage > 1) {
      state.setCurrentPage(state.currentPage - 1)
    } else if (chapter.previous) {
      router.push(`/reader/${series.id}/${chapter.previous.id}`)
    }
  }, [chapter.previous, router, series.id])

  usePinchZoom(pinchZoom && hydrated, surfaceRef)

  // Keyboard reader controls. Vertical mode keeps native scrolling; paged mode
  // maps navigation keys explicitly.
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null
      if (
        target &&
        (target.closest('input, textarea, select, [contenteditable="true"]') ||
          target.closest('[role="dialog"]'))
      ) {
        return
      }
      const state = useReaderStore.getState()
      const paged = state.layout === 'paged'

      if (event.key === '+' || event.key === '=') {
        if (pinchZoom) {
          state.setZoom(state.zoom + ZOOM_STEP)
          event.preventDefault()
        }
        return
      }
      if (event.key === '-' || event.key === '_') {
        if (pinchZoom) {
          state.setZoom(state.zoom - ZOOM_STEP)
          event.preventDefault()
        }
        return
      }
      if (event.key === '0') {
        if (pinchZoom) {
          state.setZoom(1)
          event.preventDefault()
        }
        return
      }
      if (!paged) return

      const forwardKey =
        (state.direction === 'ltr' && event.key === 'ArrowRight') ||
        (state.direction === 'rtl' && event.key === 'ArrowLeft')
      const backKey =
        (state.direction === 'ltr' && event.key === 'ArrowLeft') ||
        (state.direction === 'rtl' && event.key === 'ArrowRight')

      if (event.key === 'PageDown' || event.key === ' ' || forwardKey) {
        event.preventDefault()
        goToNextPage()
      } else if (event.key === 'PageUp' || backKey) {
        event.preventDefault()
        goToPreviousPage()
      } else if (event.key === 'Home') {
        event.preventDefault()
        state.setCurrentPage(1)
      } else if (event.key === 'End') {
        event.preventDefault()
        state.setCurrentPage(totalPages)
      }
    }

    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [pinchZoom, goToNextPage, goToPreviousPage, totalPages])

  const currentImage = images[currentPage - 1] ?? images[0]
  const pageStyle = useMemo(
    () =>
      ({
        '--reader-zoom': String(zoom)
      }) as CSSProperties,
    [zoom]
  )

  return (
    <div className="reader-surface min-h-screen" style={pageStyle}>
      <ReaderToolbar
        series={series}
        chapter={chapter}
        currentPage={currentPage}
        totalPages={totalPages}
        onOpenControls={() => setControlsOpen(true)}
        onOpenHelp={() => setHelpOpen(true)}
      />

      <div className="container-content">
        {dataSaver ? (
          <p role="status" className="pt-3 text-xs text-muted-foreground">
            {t('dataSaver')}
          </p>
        ) : null}
        {notice ? (
          <p role="status" className="pt-3 text-sm font-medium text-foreground">
            {notice}
          </p>
        ) : null}

        {resume && !resumeDismissed ? (
          <div
            role="region"
            aria-label={t('resumeTitle')}
            className="mt-3 flex flex-wrap items-center justify-between gap-3 rounded-sm border border-border bg-surface-alt px-4 py-3"
          >
            <div>
              <p className="text-sm font-medium">{t('resumeTitle')}</p>
              <p className="text-xs text-muted-foreground">
                {t('resumeBody', { page: resume.page, total: resume.totalPages })}
              </p>
            </div>
            <div className="flex gap-2">
              <Button
                size="sm"
                onClick={() => {
                  jumpToPage(resume.page)
                  setResumeDismissed(true)
                }}
              >
                {t('resumeContinue', { page: resume.page })}
              </Button>
              <Button
                size="sm"
                variant="ghost"
                onClick={() => {
                  jumpToPage(1)
                  setResumeDismissed(true)
                }}
              >
                {t('resumeStart')}
              </Button>
            </div>
          </div>
        ) : null}
      </div>

      <div ref={surfaceRef} className={vertical ? 'overflow-x-auto' : ''}>
        {images.length === 0 ? (
          <div className="container-content py-16 text-center">
            <p className="font-display text-2xl">{t('noPages')}</p>
          </div>
        ) : vertical ? (
          <div
            className="mx-auto flex w-full flex-col gap-2 px-2 py-4"
            style={{ width: `calc(min(100%, 42rem) * ${zoom})` }}
          >
            {images.map((image, index) => (
              <VerticalReaderPage
                key={`${chapter.id}-${image.page}`}
                image={image}
                status={loader.status(image.page)}
                dataSaver={dataSaver}
                priority={index === 0}
                onVisible={onVisiblePage}
                onLoad={loader.markLoaded}
                onError={loader.markError}
                onRetry={loader.retry}
              />
            ))}
          </div>
        ) : (
          <div
            className="mx-auto flex min-h-[calc(100vh-7rem)] w-full max-w-[90rem] flex-col justify-center px-3 py-4"
            dir={direction === 'rtl' ? 'rtl' : 'ltr'}
          >
            {currentImage ? (
              <PagedReaderPage
                key={`${chapter.id}-${currentPage}`}
                image={currentImage}
                dataSaver={dataSaver}
                fit={fit}
                zoom={zoom}
                onLoad={() => undefined}
                onError={() => undefined}
              />
            ) : (
              <p className="text-center text-muted-foreground">{t('noPages')}</p>
            )}
          </div>
        )}
      </div>

      {!vertical && images.length > 0 ? (
        <div className="container-content flex items-center justify-between gap-3 pt-2 pb-8">
          <Button
            variant="secondary"
            onClick={goToPreviousPage}
            disabled={currentPage <= 1 && !chapter.previous}
          >
            {t('keyPreviousPage')}
          </Button>
          <span className="tabular text-sm text-muted-foreground">
            {t('pageProgress', { page: currentPage, total: totalPages })}
          </span>
          {chapter.next && currentPage >= totalPages ? (
            <Button
              variant="secondary"
              onClick={() => router.push(`/reader/${series.id}/${chapter.next?.id ?? ''}`)}
            >
              {t('nextChapter')}
            </Button>
          ) : (
            <Button variant="secondary" onClick={goToNextPage} disabled={currentPage >= totalPages}>
              {t('keyNextPage')}
            </Button>
          )}
        </div>
      ) : null}

      <ReaderControls
        open={controlsOpen}
        onOpenChange={setControlsOpen}
        auto={auto}
        onOpenHelp={() => {
          setControlsOpen(false)
          setHelpOpen(true)
        }}
      />
      <ReaderShortcuts open={helpOpen} onOpenChange={setHelpOpen} />
    </div>
  )
}
