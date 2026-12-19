'use client'

import { useEffect, useMemo, useRef, useState } from 'react'
import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { useLibraryStore, sortLibraryRecords } from '@/state/library'
import { runLibraryRefresh } from '@/lib/library/refresh'
import { hasNewChapter, parseLibraryExport, serializeLibraryExport } from '@/db/library-schema'
import { clearProgress, getProgressBySeries, type ReadingProgress } from '@/db/progress'
import { formatDate, formatTime } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { CoverImage } from '@/components/series/cover-image'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle
} from '@/components/ui/dialog'
import { EmptyState } from '@/components/states/async-state'

function useHydratedLibrary() {
  const hydrated = useLibraryStore((state) => state.hydrated)
  useEffect(() => {
    void useLibraryStore.getState().hydrate()
  }, [])
  return hydrated
}

export function LibraryScreen({ locale }: { locale: string }) {
  const hydrated = useHydratedLibrary()
  const records = useLibraryStore((state) => state.records)
  const refresh = useLibraryStore((state) => state.refresh)
  const t = useTranslations('library')
  const common = useTranslations('common')
  const a11y = useTranslations('a11y')
  const items = useMemo(() => sortLibraryRecords(records), [records])

  let refreshMessage = t('statusOk')
  if (refresh.mode === 'partial') {
    refreshMessage = t('statusPartial', { count: refresh.failedCount })
  } else if (refresh.mode === 'offline') {
    refreshMessage = t('statusOffline')
  } else if (refresh.mode === 'rate_limited') {
    refreshMessage = t('statusRateLimited', { seconds: refresh.retryAfterSeconds ?? 60 })
  } else if (refresh.mode === 'error') {
    refreshMessage = t('statusError')
  }
  const [confirmReset, setConfirmReset] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const [progressBySeries, setProgressBySeries] = useState<Record<string, ReadingProgress>>({})
  const importInput = useRef<HTMLInputElement>(null)

  useEffect(() => {
    let active = true
    void getProgressBySeries(items.map((item) => item.id)).then((result) => {
      if (active) setProgressBySeries(result)
    })
    return () => {
      active = false
    }
  }, [items])

  const remove = async (id: string) => {
    await useLibraryStore.getState().remove(id)
  }

  const exportLibrary = () => {
    const payload = serializeLibraryExport(Object.values(records))
    const blob = new Blob([payload], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = `chae-library-${new Date().toISOString().slice(0, 10)}.json`
    anchor.click()
    URL.revokeObjectURL(url)
    setNotice(null)
  }

  const importLibrary = async (file: File) => {
    try {
      const text = await file.text()
      const parsed: unknown = JSON.parse(text)
      const imported = parseLibraryExport(parsed)
      if (!imported) {
        setNotice(t('importError'))
        return
      }
      await useLibraryStore.getState().replaceAll(imported)
      setNotice(t('importSuccess', { count: imported.length }))
    } catch {
      setNotice(t('importError'))
    }
  }

  const resetLibrary = async () => {
    await useLibraryStore.getState().reset()
    await clearProgress()
    setConfirmReset(false)
    setNotice(null)
  }

  if (!hydrated) {
    return (
      <div className="space-y-4" aria-busy="true">
        <div className="skeleton h-8 w-48" />
        <div className="skeleton h-24 w-full" />
        <div className="skeleton h-24 w-full" />
      </div>
    )
  }

  return (
    <div>
      <section className="border-b border-border pb-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <h1 className="page-title font-display text-4xl leading-tight sm:text-5xl">
              {t('title')}
            </h1>
            <p className="mt-3 max-w-2xl text-[0.95rem] leading-relaxed text-muted-foreground">
              {t('description')}
            </p>
          </div>
          <Button
            variant="secondary"
            onClick={() => void runLibraryRefresh({ manual: true })}
            disabled={refresh.running}
          >
            {refresh.running ? t('refreshing') : t('manualRefresh')}
          </Button>
        </div>

        <div className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-muted-foreground">
          <span>{t('savedCount', { count: items.length })}</span>
          <span>
            {refresh.lastRunAt
              ? t('lastUpdated', { date: formatDate(refresh.lastRunAt, locale) ?? '' })
              : t('neverChecked')}
          </span>
          <span role="status">{refreshMessage}</span>
        </div>
        {refresh.nextAllowedAt ? (
          <p className="mt-1 text-xs text-muted-foreground">
            {t('refreshSkipped', { time: formatTime(refresh.nextAllowedAt, locale) ?? '' })}
          </p>
        ) : null}
        {notice ? (
          <p role="status" className="mt-2 text-sm text-foreground">
            {notice}
          </p>
        ) : null}
      </section>

      {items.length === 0 ? (
        <div className="mt-8">
          <EmptyState
            title={t('emptyTitle')}
            body={t('emptyBody')}
            actionHref="/search"
            actionLabel={t('browse')}
          />
        </div>
      ) : (
        <ul className="mt-2">
          {items.map((record) => {
            const latest = record.latestChapter
            const progress = progressBySeries[record.id]
            const continueHref = progress
              ? `/reader/${record.id}/${progress.chapterId}`
              : `/series/${record.id}`
            return (
              <li
                key={record.id}
                className="grid grid-cols-[4rem_minmax(0,1fr)] gap-4 border-b border-border py-4 sm:grid-cols-[4.5rem_minmax(0,1fr)_auto] sm:items-center"
              >
                <Link href={`/series/${record.id}`} className="cover-frame w-16 sm:w-18">
                  <CoverImage
                    src={record.cover}
                    title={record.title}
                    alt={a11y('coverOf', { title: record.title })}
                    sizes="72px"
                  />
                </Link>

                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <Link
                      href={`/series/${record.id}`}
                      className="line-clamp-1 font-medium text-foreground hover:text-accent"
                    >
                      {record.title}
                    </Link>
                    {hasNewChapter(record) ? (
                      <span className="rounded-xs bg-accent px-1.5 py-0.5 text-[0.7rem] font-semibold text-accent-foreground">
                        {t('newChapter')}
                      </span>
                    ) : null}
                  </div>
                  <p className="mt-1 text-xs text-muted-foreground">
                    {[record.format, record.status].filter(Boolean).join(' · ')}
                  </p>
                  <p className="mt-1 text-xs text-muted-foreground">
                    {latest?.number ? t('chapter', { number: latest.number }) : t('noProgress')}
                    {progress
                      ? ` · ${t('progress', { page: progress.page, total: progress.totalPages })}`
                      : ''}
                    {record.lastCheckedAt
                      ? ` · ${t('lastUpdated', {
                          date: formatDate(record.lastCheckedAt, locale) ?? ''
                        })}`
                      : ''}
                  </p>
                  {record.lastError ? (
                    <p className="mt-1 text-xs text-destructive">{t('statusError')}</p>
                  ) : null}
                </div>

                <div className="col-span-2 flex flex-wrap items-center gap-2 sm:col-span-1 sm:justify-end">
                  <Link
                    href={continueHref}
                    className="inline-flex min-h-9 items-center rounded-sm border border-border-strong px-3 text-sm hover:bg-surface-alt"
                  >
                    {progress ? t('continue') : t('openSeries')}
                  </Link>
                  <button
                    type="button"
                    onClick={() => void remove(record.id)}
                    className="inline-flex min-h-9 items-center rounded-sm px-2 text-sm text-muted-foreground hover:bg-surface-alt hover:text-foreground"
                    aria-label={`${t('remove')}: ${record.title}`}
                  >
                    {t('remove')}
                  </button>
                </div>
              </li>
            )
          })}
        </ul>
      )}

      <section className="mt-10 border-t border-border pt-6">
        <h2 className="font-display text-xl">{t('dataTitle')}</h2>
        <p className="mt-1 text-sm text-muted-foreground">{t('exportHint')}</p>
        <div className="mt-4 flex flex-wrap gap-2">
          <Button variant="secondary" onClick={exportLibrary} disabled={items.length === 0}>
            {t('export')}
          </Button>
          <Button variant="secondary" onClick={() => importInput.current?.click()}>
            {t('import')}
          </Button>
          <input
            ref={importInput}
            type="file"
            accept="application/json,.json"
            className="sr-only"
            aria-label={t('import')}
            onChange={(event) => {
              const file = event.target.files?.[0]
              if (file) void importLibrary(file)
              event.target.value = ''
            }}
          />
          <Button variant="ghost" onClick={() => setConfirmReset(true)}>
            {t('reset')}
          </Button>
        </div>
        <p className="mt-2 max-w-2xl text-xs leading-relaxed text-muted-foreground">
          {t('importHint')}
        </p>
      </section>

      <Dialog open={confirmReset} onOpenChange={setConfirmReset}>
        <DialogContent closeLabel={common('close')} className="max-w-md">
          <DialogHeader>
            <DialogTitle>{t('resetConfirmTitle')}</DialogTitle>
            <DialogDescription>{t('resetConfirmBody')}</DialogDescription>
          </DialogHeader>
          <div className="flex flex-wrap justify-end gap-2">
            <Button variant="ghost" onClick={() => setConfirmReset(false)}>
              {common('cancel')}
            </Button>
            <Button variant="destructive" onClick={() => void resetLibrary()}>
              {t('confirmReset')}
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}
