'use client'

import { useState } from 'react'
import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { clientApi } from '@/lib/api/client'
import type { ChapterList, ChapterSummary } from '@/lib/api/contracts'
import type { ApiError } from '@/lib/api/errors'
import { formatDate } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { ErrorState } from '@/components/states/async-state'

export function ChapterListPanel({
  seriesId,
  initial,
  locale
}: {
  seriesId: string
  initial: ChapterList
  locale: string
}) {
  const t = useTranslations('series')
  const common = useTranslations('common')
  const [items, setItems] = useState<ChapterSummary[]>(initial.items)
  const [cursor, setCursor] = useState<string | null>(initial.nextCursor ?? null)
  const [hasNext, setHasNext] = useState(initial.hasNext)
  const [sortOrder, setSortOrder] = useState<'asc' | 'desc'>(
    initial.sortOrder === 'asc' ? 'asc' : 'desc'
  )
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const loadFirstPage = async (order: 'asc' | 'desc') => {
    setLoading(true)
    setError(null)
    const result = await clientApi.chapters(seriesId, { sortOrder: order, limit: 30 })
    if (result.ok) {
      setItems(result.data.items)
      setCursor(result.data.nextCursor ?? null)
      setHasNext(result.data.hasNext)
      setSortOrder(order)
    } else {
      setError(result.error)
    }
    setLoading(false)
  }

  const loadMore = async () => {
    if (!cursor || loading) return
    setLoading(true)
    setError(null)
    const result = await clientApi.chapters(seriesId, {
      cursor,
      sortOrder,
      limit: 30
    })
    if (result.ok) {
      setItems((current) => {
        const seen = new Set(current.map((item) => item.id))
        return [...current, ...result.data.items.filter((item) => !seen.has(item.id))]
      })
      setCursor(result.data.nextCursor ?? null)
      setHasNext(result.data.hasNext)
    } else {
      setError(result.error)
    }
    setLoading(false)
  }

  return (
    <div>
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border pb-3">
        <h2 className="font-display text-2xl">{t('chapters')}</h2>
        <div className="flex items-center gap-1" role="group" aria-label={t('newestFirst')}>
          <button
            type="button"
            onClick={() => void loadFirstPage('desc')}
            disabled={loading || sortOrder === 'desc'}
            aria-pressed={sortOrder === 'desc'}
            className={`inline-flex min-h-9 items-center rounded-sm px-2.5 text-sm ${
              sortOrder === 'desc'
                ? 'bg-surface-alt text-foreground'
                : 'text-muted-foreground hover:bg-surface-alt hover:text-foreground'
            }`}
          >
            {t('newestFirst')}
          </button>
          <button
            type="button"
            onClick={() => void loadFirstPage('asc')}
            disabled={loading || sortOrder === 'asc'}
            aria-pressed={sortOrder === 'asc'}
            className={`inline-flex min-h-9 items-center rounded-sm px-2.5 text-sm ${
              sortOrder === 'asc'
                ? 'bg-surface-alt text-foreground'
                : 'text-muted-foreground hover:bg-surface-alt hover:text-foreground'
            }`}
          >
            {t('oldestFirst')}
          </button>
        </div>
      </div>

      {items.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">{t('noChapters')}</p>
      ) : (
        <ol className="mt-1">
          {items.map((chapter) => {
            const number =
              chapter.number !== null && chapter.number !== undefined
                ? String(chapter.number)
                : null
            const released = formatDate(chapter.releasedAt, locale)
            return (
              <li key={chapter.id}>
                <Link
                  href={`/reader/${seriesId}/${chapter.id}`}
                  className="group grid grid-cols-[minmax(0,1fr)_auto] items-baseline gap-3 border-b border-border py-3 last:border-b-0"
                >
                  <span className="min-w-0">
                    <span className="block truncate text-[0.95rem] font-medium text-foreground group-hover:text-accent">
                      {number ? t('chapterLabel', { number }) : t('chapterUntitled')}
                      {chapter.title ? (
                        <span className="font-normal text-muted-foreground">
                          {' '}
                          · {chapter.title}
                        </span>
                      ) : null}
                    </span>
                  </span>
                  {released ? (
                    <span className="tabular shrink-0 text-xs text-muted-foreground">
                      {released}
                    </span>
                  ) : null}
                </Link>
              </li>
            )
          })}
        </ol>
      )}

      {error ? (
        <div className="mt-4">
          <ErrorState error={error} compact onRetry={() => void loadMore()} />
        </div>
      ) : null}

      <div className="mt-5 flex items-center justify-between gap-3">
        {hasNext || loading ? (
          <Button variant="secondary" onClick={() => void loadMore()} disabled={loading}>
            {loading ? common('loading') : t('loadMoreChapters')}
          </Button>
        ) : (
          <p className="text-sm text-muted-foreground">{t('allChaptersLoaded')}</p>
        )}
        <span className="tabular text-xs text-muted-foreground">
          {t('chapters')}: {items.length}
        </span>
      </div>
    </div>
  )
}
