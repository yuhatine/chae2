import type { Metadata } from 'next'
import { notFound } from 'next/navigation'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import { Link } from '@/i18n/navigation'
import { formatDate, formatNumber } from '@/lib/utils'
import { CoverImage } from '@/components/series/cover-image'
import { SeriesActions } from '@/components/series/series-actions'
import { SaveToLibrary } from '@/components/series/save-to-library'
import { ChapterListPanel } from '@/components/series/chapter-list-panel'
import { SeriesCard } from '@/components/series/series-card'
import { ErrorState } from '@/components/states/async-state'

interface SeriesPageProps {
  params: Promise<{ locale: string; id: string }>
}

export async function generateMetadata({ params }: SeriesPageProps): Promise<Metadata> {
  const { locale, id } = await params
  const t = await getTranslations({ locale, namespace: 'series' })
  const result = await serverApi.detail(id)
  if (!result.ok) {
    return { title: t('details') }
  }
  return {
    title: result.data.title,
    description: result.data.description?.slice(0, 180) ?? t('noDescription'),
    alternates: { canonical: `./${id}` }
  }
}

export default async function SeriesPage({ params }: SeriesPageProps) {
  const { locale, id } = await params
  setRequestLocale(locale)

  const [detail, chapters, firstChapter, similar, reviews] = await Promise.all([
    serverApi.detail(id),
    serverApi.chapters(id, { limit: 30, sortOrder: 'desc' }),
    serverApi.chapters(id, { limit: 1, sortOrder: 'asc' }),
    serverApi.similar(id),
    serverApi.reviews(id, undefined, 10)
  ])

  const t = await getTranslations('series')
  const a11y = await getTranslations('a11y')

  if (!detail.ok) {
    if (detail.error.kind === 'not_found') notFound()
    return (
      <div className="container-content py-12">
        <ErrorState error={detail.error} />
      </div>
    )
  }

  const series = detail.data
  const firstItem = firstChapter.ok
    ? firstChapter.data.items[0]
    : chapters.ok
      ? chapters.data.items[chapters.data.items.length - 1]
      : undefined
  const firstNumber =
    firstItem?.number !== null && firstItem?.number !== undefined ? String(firstItem.number) : null

  const stats: Array<{ label: string; value: string }> = []
  if (series.rating !== null && series.rating !== undefined) {
    stats.push({
      label: t('rating'),
      value:
        formatNumber(series.rating, locale) +
        (series.ratingCount ? ` (${t('ratedBy', { count: series.ratingCount })})` : '')
    })
  }
  if (series.views !== null && series.views !== undefined) {
    stats.push({ label: t('views'), value: formatNumber(series.views, locale) })
  }
  if (series.bookmarks !== null && series.bookmarks !== undefined) {
    stats.push({ label: t('bookmarks'), value: formatNumber(series.bookmarks, locale) })
  }
  if (series.totalChapters !== null && series.totalChapters !== undefined) {
    stats.push({ label: t('totalChapters'), value: formatNumber(series.totalChapters, locale) })
  }

  const facts: Array<[string, string]> = []
  if (series.status) facts.push([t('status'), series.status])
  if (series.format) facts.push([t('format'), series.format])
  if (series.type) facts.push([t('type'), series.type])
  if (
    series.releaseYear !== null &&
    series.releaseYear !== undefined &&
    series.releaseYear !== ''
  ) {
    facts.push([t('year'), String(series.releaseYear)])
  }

  return (
    <div className="container-content py-8 sm:py-12">
      <Link href="/" className="text-sm font-medium text-accent underline-offset-4 hover:underline">
        {t('backToDiscover')}
      </Link>

      <header className="mt-5 grid gap-8 md:grid-cols-[minmax(0,14rem)_minmax(0,1fr)] lg:grid-cols-[minmax(0,17rem)_minmax(0,1fr)] lg:gap-12">
        <div className="cover-frame mx-auto w-48 shadow-raised sm:w-56 md:mx-0 md:w-full">
          <CoverImage
            src={series.cover}
            title={series.title}
            alt={a11y('coverOf', { title: series.title })}
            priority
            sizes="(max-width: 768px) 45vw, 272px"
          />
        </div>

        <div className="min-w-0">
          <h1 className="page-title font-display text-4xl leading-[1.06] text-balance sm:text-5xl">
            {series.title}
          </h1>
          {series.alternativeTitle ? (
            <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
              {series.alternativeTitle}
            </p>
          ) : null}

          {facts.length > 0 ? (
            <dl className="mt-4 flex flex-wrap gap-x-6 gap-y-1 text-sm">
              {facts.map(([label, value]) => (
                <div key={label} className="flex gap-1.5">
                  <dt className="text-muted-foreground">{label}:</dt>
                  <dd className="font-medium text-foreground">{value}</dd>
                </div>
              ))}
            </dl>
          ) : null}

          <div className="mt-4 space-y-1 text-sm">
            {series.authors.length > 0 ? (
              <p>
                <span className="text-muted-foreground">{t('authors')}: </span>
                <span>{series.authors.map((entry) => entry.name).join(', ')}</span>
              </p>
            ) : null}
            {series.artists.length > 0 ? (
              <p>
                <span className="text-muted-foreground">{t('artists')}: </span>
                <span>{series.artists.map((entry) => entry.name).join(', ')}</span>
              </p>
            ) : null}
          </div>

          {series.description ? (
            <p className="prose-comic mt-5 text-[0.95rem]">{series.description}</p>
          ) : (
            <p className="mt-5 text-sm text-muted-foreground">{t('noDescription')}</p>
          )}

          <div className="mt-6 flex flex-wrap gap-2">
            <SeriesActions
              seriesId={series.id}
              firstChapterId={firstItem?.id ?? null}
              firstChapterNumber={firstNumber}
            />
          </div>
          <div className="mt-3">
            <SaveToLibrary series={series} markSeen />
          </div>

          {stats.length > 0 ? (
            <dl className="mt-6 grid grid-cols-2 gap-4 border-t border-border pt-4 sm:grid-cols-4">
              {stats.map((stat) => (
                <div key={stat.label}>
                  <dt className="text-xs text-muted-foreground">{stat.label}</dt>
                  <dd className="tabular mt-0.5 text-sm font-medium">{stat.value}</dd>
                </div>
              ))}
            </dl>
          ) : null}

          {series.genres.length > 0 || series.themes.length > 0 || series.subformats.length > 0 ? (
            <div className="mt-5 flex flex-wrap gap-x-4 gap-y-2 text-sm">
              {series.genres.map((entry) => (
                <Link
                  key={`genre-${entry.slug}`}
                  href={`/search?genre=${encodeURIComponent(entry.slug)}`}
                  className="text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
                >
                  {entry.name}
                </Link>
              ))}
              {series.themes.map((entry) => (
                <Link
                  key={`theme-${entry.slug}`}
                  href={`/search?theme=${encodeURIComponent(entry.slug)}`}
                  className="text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
                >
                  {entry.name}
                </Link>
              ))}
              {series.subformats.map((entry) => (
                <Link
                  key={`subformat-${entry.slug}`}
                  href={`/search?subformat=${encodeURIComponent(entry.slug)}`}
                  className="text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
                >
                  {entry.name}
                </Link>
              ))}
            </div>
          ) : null}
        </div>
      </header>

      <div className="mt-12 grid gap-12 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
        <div className="min-w-0 space-y-12">
          <section>
            {chapters.ok ? (
              <ChapterListPanel seriesId={series.id} initial={chapters.data} locale={locale} />
            ) : (
              <div>
                <h2 className="font-display text-2xl">{t('chapters')}</h2>
                <p className="mt-2 mb-3 text-sm text-muted-foreground">
                  {t('chaptersUnavailable')}
                </p>
                <ErrorState error={chapters.error} compact />
              </div>
            )}
          </section>

          <section>
            <div className="border-b border-border pb-3">
              <h2 className="font-display text-2xl">{t('reviews')}</h2>
            </div>
            {!reviews.ok ? (
              <div className="mt-4">
                <p className="mb-3 text-sm text-muted-foreground">{t('reviewsUnavailable')}</p>
                <ErrorState error={reviews.error} compact />
              </div>
            ) : reviews.data.items.length === 0 ? (
              <p className="mt-4 text-sm text-muted-foreground">{t('noReviews')}</p>
            ) : (
              <ul className="mt-1">
                {reviews.data.items.slice(0, 6).map((review) => {
                  const authorName =
                    review.author?.name || review.author?.username || t('anonymous')
                  const created = formatDate(review.createdAt, locale)
                  return (
                    <li key={review.id} className="border-b border-border py-4 last:border-b-0">
                      <div className="flex flex-wrap items-baseline justify-between gap-2">
                        <p className="text-sm font-medium">
                          {authorName}
                          {review.score !== null && review.score !== undefined ? (
                            <span className="tabular ml-2 text-sm text-muted-foreground">
                              {formatNumber(review.score, locale)}
                            </span>
                          ) : null}
                        </p>
                        {created ? (
                          <span className="text-xs text-muted-foreground">{created}</span>
                        ) : null}
                      </div>
                      {review.isSpoiler ? (
                        <details className="mt-1.5">
                          <summary className="text-sm font-medium text-warning">
                            {t('spoiler')}
                          </summary>
                          <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
                            {review.text}
                          </p>
                        </details>
                      ) : (
                        <p className="mt-1.5 text-sm leading-relaxed text-muted-foreground">
                          {review.text}
                        </p>
                      )}
                    </li>
                  )
                })}
              </ul>
            )}
          </section>
        </div>

        <aside aria-label={t('similar')}>
          <div className="border-b border-border pb-3">
            <h2 className="font-display text-2xl">{t('similar')}</h2>
          </div>
          {!similar.ok ? (
            <div className="mt-4">
              <p className="mb-3 text-sm text-muted-foreground">{t('similarUnavailable')}</p>
              <ErrorState error={similar.error} compact />
            </div>
          ) : similar.data.items.length === 0 ? (
            <p className="mt-4 text-sm text-muted-foreground">{t('noSimilar')}</p>
          ) : (
            <div className="mt-4 grid grid-cols-2 gap-x-4 gap-y-6">
              {similar.data.items.slice(0, 8).map((item) => (
                <SeriesCard key={item.id} series={item} />
              ))}
            </div>
          )}
        </aside>
      </div>
    </div>
  )
}
