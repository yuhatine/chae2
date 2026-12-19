import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import type { CatalogParams } from '@/lib/api/contracts'
import { parseCatalogSearch } from '@/lib/catalog/search-params'
import { dedupeSeries } from '@/lib/catalog/series'
import { CatalogFilters } from '@/components/catalog/catalog-filters'
import { SeriesCard } from '@/components/series/series-card'
import { EmptyState, ErrorState } from '@/components/states/async-state'
import { Link } from '@/i18n/navigation'

interface SearchPageProps {
  params: Promise<{ locale: string }>
  searchParams: Promise<Record<string, string | string[] | undefined>>
}

export async function generateMetadata({ params }: SearchPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'search' })
  return { title: t('title'), description: t('description'), alternates: { canonical: './' } }
}

export default async function SearchPage({ params, searchParams }: SearchPageProps) {
  const { locale } = await params
  const raw = await searchParams
  setRequestLocale(locale)

  const { params: search, invalid } = parseCatalogSearch(raw)
  const t = await getTranslations('search')
  const common = await getTranslations('common')

  if (invalid) {
    return (
      <div className="container-content py-12">
        <h1 className="page-title font-display text-4xl">{t('title')}</h1>
        <div className="mt-8">
          <EmptyState
            title={t('noResultsTitle')}
            body={t('noResultsBody')}
            actionHref="/search"
            actionLabel={t('clearFilters')}
          />
        </div>
      </div>
    )
  }

  const catalogParams: CatalogParams = {
    q: search.q,
    type: search.type,
    status: search.status,
    format: search.format,
    subformat: search.subformat,
    genre: search.genre,
    theme: search.theme,
    author: search.author,
    artist: search.artist,
    minChapters: search.min_chapters,
    sort: search.sort,
    sortOrder: search.sort_order,
    page: search.page,
    limit: search.limit ?? 24
  }

  const [filters, authors, artists, list] = await Promise.all([
    serverApi.filters(),
    serverApi.taxonomies('author', 100),
    serverApi.taxonomies('artist', 100),
    serverApi.seriesList(catalogParams)
  ])

  if (!filters.ok) {
    return (
      <div className="container-content py-12">
        <h1 className="page-title font-display text-4xl">{t('title')}</h1>
        <div className="mt-8">
          <ErrorState error={filters.error} />
        </div>
      </div>
    )
  }

  if (!list.ok) {
    return (
      <div className="container-content py-12">
        <h1 className="page-title font-display text-4xl">{t('title')}</h1>
        <div className="mt-8">
          <ErrorState error={list.error} />
        </div>
      </div>
    )
  }

  const items = dedupeSeries(list.data.items)
  const page = list.data.pagination.page
  const hasNext = list.data.pagination.hasNext
  const buildPageHref = (target: number) => {
    const query = new URLSearchParams()
    for (const [key, value] of Object.entries(search)) {
      if (value === undefined || value === '') continue
      query.set(key, String(value))
    }
    if (target > 1) query.set('page', String(target))
    else query.delete('page')
    const serialized = query.toString()
    return serialized ? `/search?${serialized}` : '/search'
  }

  return (
    <div className="container-content py-8 sm:py-12">
      <header className="border-b border-border pb-6">
        <h1 className="page-title font-display text-4xl leading-tight sm:text-5xl">{t('title')}</h1>
        <p className="mt-3 max-w-2xl text-[0.95rem] leading-relaxed text-muted-foreground">
          {t('description')}
        </p>
      </header>

      <div className="mt-8 grid gap-10 lg:grid-cols-[17rem_minmax(0,1fr)]">
        <CatalogFilters
          options={filters.data}
          authors={authors.ok ? authors.data.items : []}
          artists={artists.ok ? artists.data.items : []}
          initial={catalogParams}
        />

        <section aria-live="polite">
          <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-border pb-3">
            <p className="text-sm text-muted-foreground">
              {search.q
                ? t('resultsFor', { query: search.q })
                : t('results', { count: list.data.pagination.count })}
            </p>
            <p className="tabular text-sm text-muted-foreground">{t('pageIndicator', { page })}</p>
          </div>

          {items.length === 0 ? (
            <div className="mt-6">
              <EmptyState
                title={
                  search.q || Object.keys(search).length > 0
                    ? t('noResultsTitle')
                    : t('emptyCatalog')
                }
                body={t('noResultsBody')}
                actionHref="/search"
                actionLabel={t('clearFilters')}
              />
            </div>
          ) : (
            <>
              <div className="mt-6 grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 xl:grid-cols-4">
                {items.map((series, index) => (
                  <SeriesCard key={series.id} series={series} priority={index < 4} />
                ))}
              </div>

              <nav
                aria-label={common('page')}
                className="mt-10 flex items-center justify-between gap-3 border-t border-border pt-5"
              >
                {page > 1 ? (
                  <Link
                    href={buildPageHref(page - 1)}
                    className="inline-flex min-h-10 items-center rounded-sm border border-border-strong px-3 text-sm font-medium hover:bg-surface-alt"
                  >
                    {t('previousPage')}
                  </Link>
                ) : (
                  <span aria-disabled="true" className="text-sm text-muted-foreground opacity-60">
                    {t('previousPage')}
                  </span>
                )}
                <span className="tabular text-sm text-muted-foreground">
                  {t('pageIndicator', { page })}
                </span>
                {hasNext ? (
                  <Link
                    href={buildPageHref(page + 1)}
                    className="inline-flex min-h-10 items-center rounded-sm border border-border-strong px-3 text-sm font-medium hover:bg-surface-alt"
                  >
                    {t('nextPage')}
                  </Link>
                ) : (
                  <span aria-disabled="true" className="text-sm text-muted-foreground opacity-60">
                    {t('nextPage')}
                  </span>
                )}
              </nav>
            </>
          )}
        </section>
      </div>
    </div>
  )
}
