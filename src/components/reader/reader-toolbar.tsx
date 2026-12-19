'use client'

import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import type { Chapter } from '@/lib/api/contracts'
import type { Series } from '@/lib/api/contracts'
import { ChevronLeftIcon, ChevronRightIcon } from '@/components/ui/icons'

export function ReaderToolbar({
  series,
  chapter,
  currentPage,
  totalPages,
  onOpenControls,
  onOpenHelp
}: {
  series: Pick<Series, 'id' | 'title'>
  chapter: Chapter
  currentPage: number
  totalPages: number
  onOpenControls: () => void
  onOpenHelp: () => void
}) {
  const t = useTranslations('reader')
  const chapterLabel =
    chapter.number !== null && chapter.number !== undefined
      ? t('chapter', { number: String(chapter.number) })
      : t('chapterUntitled')

  return (
    <div className="reader-toolbar sticky top-0 z-30 border-b border-border bg-reader-bg/95 backdrop-blur-[2px]">
      <div className="mx-auto flex min-h-14 w-full max-w-[92rem] flex-wrap items-center gap-x-4 gap-y-1 px-3 py-2 sm:px-5">
        <Link
          href={`/series/${series.id}`}
          className="inline-flex min-h-10 items-center gap-1 rounded-sm pr-2 text-sm font-medium text-reader-ink hover:bg-surface-alt"
        >
          <ChevronLeftIcon />
          <span>{t('backToSeries')}</span>
        </Link>

        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-medium text-reader-ink">
            {series.title}
            <span className="text-muted-foreground"> · {chapterLabel}</span>
          </p>
          {chapter.title ? (
            <p className="truncate text-xs text-muted-foreground">{chapter.title}</p>
          ) : null}
        </div>

        <span className="tabular text-xs text-muted-foreground">
          {t('pageProgress', { page: currentPage, total: totalPages })}
        </span>

        <div className="flex items-center gap-1">
          {chapter.previous ? (
            <Link
              href={`/reader/${series.id}/${chapter.previous.id}`}
              className="inline-flex min-h-10 items-center gap-1 rounded-sm px-2 text-sm text-reader-ink hover:bg-surface-alt"
              aria-label={t('previousChapter')}
            >
              <ChevronLeftIcon />
              <span className="hidden sm:inline">{t('previousChapter')}</span>
            </Link>
          ) : (
            <span
              aria-disabled="true"
              className="inline-flex min-h-10 items-center gap-1 px-2 text-sm text-muted-foreground opacity-50"
            >
              <ChevronLeftIcon />
              <span className="hidden sm:inline">{t('previousChapter')}</span>
            </span>
          )}
          {chapter.next ? (
            <Link
              href={`/reader/${series.id}/${chapter.next.id}`}
              className="inline-flex min-h-10 items-center gap-1 rounded-sm px-2 text-sm text-reader-ink hover:bg-surface-alt"
              aria-label={t('nextChapter')}
            >
              <span className="hidden sm:inline">{t('nextChapter')}</span>
              <ChevronRightIcon />
            </Link>
          ) : (
            <span
              aria-disabled="true"
              className="inline-flex min-h-10 items-center gap-1 px-2 text-sm text-muted-foreground opacity-50"
            >
              <span className="hidden sm:inline">{t('nextChapter')}</span>
              <ChevronRightIcon />
            </span>
          )}
          <button
            type="button"
            onClick={onOpenControls}
            className="control-border inline-flex min-h-10 items-center rounded-sm border border-border-strong bg-surface px-3 text-sm font-medium text-foreground hover:bg-surface-alt"
          >
            {t('controls')}
          </button>
          <button
            type="button"
            onClick={onOpenHelp}
            className="inline-flex min-h-10 items-center rounded-sm px-2 text-sm text-muted-foreground hover:bg-surface-alt hover:text-foreground"
          >
            {t('shortcuts')}
          </button>
        </div>
      </div>
    </div>
  )
}
