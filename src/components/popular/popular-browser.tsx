'use client'

import { useState } from 'react'
import { useTranslations } from 'next-intl'
import { clientApi } from '@/lib/api/client'
import type { PopularPeriod, Series } from '@/lib/api/contracts'
import type { ApiError } from '@/lib/api/errors'
import { dedupeSeries } from '@/lib/catalog/series'
import { SeriesCard } from '@/components/series/series-card'
import { Button } from '@/components/ui/button'
import { ErrorState } from '@/components/states/async-state'

export function PopularBrowser({
  period,
  initialItems,
  initialCursor,
  initialHasNext
}: {
  period: PopularPeriod
  initialItems: Series[]
  initialCursor: string | null
  initialHasNext: boolean
}) {
  const t = useTranslations('popular')
  const common = useTranslations('common')
  const [items, setItems] = useState(initialItems)
  const [cursor, setCursor] = useState<string | null>(initialCursor)
  const [hasNext, setHasNext] = useState(initialHasNext)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const loadMore = async () => {
    if (!cursor || loading) return
    setLoading(true)
    setError(null)
    const result = await clientApi.popular(period, cursor, 24)
    if (result.ok) {
      setItems((current) => dedupeSeries([...current, ...result.data.items]))
      setCursor(result.data.pagination.nextCursor ?? null)
      setHasNext(result.data.pagination.hasNext && Boolean(result.data.pagination.nextCursor))
    } else {
      setError(result.error)
    }
    setLoading(false)
  }

  if (items.length === 0) {
    return (
      <div className="rounded-sm border border-dashed border-border px-6 py-10 text-center">
        <h2 className="font-display text-2xl">{t('emptyTitle')}</h2>
        <p className="mt-2 text-sm text-muted-foreground">{t('emptyBody')}</p>
      </div>
    )
  }

  return (
    <div>
      <div className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-6">
        {items.map((series, index) => (
          <SeriesCard key={series.id} series={series} priority={index < 4} />
        ))}
      </div>

      {error ? (
        <div className="mt-6">
          <ErrorState error={error} compact onRetry={() => void loadMore()} />
        </div>
      ) : null}

      {hasNext || loading ? (
        <div className="mt-8 flex justify-center">
          <Button variant="secondary" onClick={() => void loadMore()} disabled={loading}>
            {loading ? common('loading') : t('loadMore')}
          </Button>
        </div>
      ) : null}
    </div>
  )
}
