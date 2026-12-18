'use client'

import { useEffect, useState } from 'react'
import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { getSeriesProgress, type ReadingProgress } from '@/db/progress'

export function SeriesActions({
  seriesId,
  firstChapterId,
  firstChapterNumber
}: {
  seriesId: string
  firstChapterId: string | null
  firstChapterNumber: string | null
}) {
  const t = useTranslations('series')
  const [progress, setProgress] = useState<ReadingProgress | null>(null)

  useEffect(() => {
    let active = true
    void getSeriesProgress(seriesId).then((result) => {
      if (active) {
        setProgress(result)
      }
    })
    return () => {
      active = false
    }
  }, [seriesId])

  if (!firstChapterId && !progress) {
    return null
  }

  return (
    <div className="flex flex-wrap gap-2">
      {progress ? (
        <Link
          href={`/reader/${seriesId}/${progress.chapterId}`}
          className="inline-flex min-h-12 items-center rounded-sm bg-accent px-5 text-sm font-medium text-accent-foreground hover:bg-accent-hover"
        >
          {progress.chapterNumber
            ? t('continueReading', { number: progress.chapterNumber })
            : t('continueReadingPlain')}
        </Link>
      ) : firstChapterId ? (
        <Link
          href={`/reader/${seriesId}/${firstChapterId}`}
          className="inline-flex min-h-12 items-center rounded-sm bg-accent px-5 text-sm font-medium text-accent-foreground hover:bg-accent-hover"
        >
          {firstChapterNumber ? t('readNow', { number: firstChapterNumber }) : t('startReading')}
        </Link>
      ) : null}

      {progress && firstChapterId && progress.chapterId !== firstChapterId ? (
        <Link
          href={`/reader/${seriesId}/${firstChapterId}`}
          className="inline-flex min-h-12 items-center rounded-sm border border-border-strong px-4 text-sm font-medium hover:bg-surface-alt"
        >
          {t('startReading')}
        </Link>
      ) : null}
    </div>
  )
}
