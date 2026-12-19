import type { Metadata } from 'next'
import { notFound } from 'next/navigation'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import { SeriesCard } from '@/components/series/series-card'
import { ErrorState } from '@/components/states/async-state'
import { Link } from '@/i18n/navigation'

interface CollectionPageProps {
  params: Promise<{ locale: string; slug: string }>
}

export async function generateMetadata({ params }: CollectionPageProps): Promise<Metadata> {
  const { locale, slug } = await params
  const t = await getTranslations({ locale, namespace: 'recommendations' })
  const result = await serverApi.recommendations(slug)
  return {
    title: result.ok && result.data.list.name ? result.data.list.name : t('collection'),
    description: result.ok ? (result.data.list.description ?? t('description')) : t('description')
  }
}

export default async function CollectionPage({ params }: CollectionPageProps) {
  const { locale, slug } = await params
  setRequestLocale(locale)
  const t = await getTranslations('recommendations')
  const result = await serverApi.recommendations(slug)

  if (!result.ok && result.error.kind === 'not_found') {
    notFound()
  }

  return (
    <div className="container-content py-8 sm:py-12">
      <Link
        href="/recommendations"
        className="text-sm font-medium text-accent underline-offset-4 hover:underline"
      >
        {t('backToCollections')}
      </Link>

      {!result.ok ? (
        <div className="mt-8">
          <ErrorState error={result.error} />
        </div>
      ) : (
        <>
          <header className="mt-4 border-b border-border pb-6">
            <p className="section-kicker">{t('collection')}</p>
            <h1 className="page-title mt-1 font-display text-4xl leading-tight sm:text-5xl">
              {result.data.list.name}
            </h1>
            {result.data.list.description ? (
              <p className="mt-3 max-w-2xl text-[0.95rem] leading-relaxed text-muted-foreground">
                {result.data.list.description}
              </p>
            ) : null}
          </header>

          {result.data.items.length === 0 ? (
            <p className="mt-8 text-sm text-muted-foreground">{t('emptyCollection')}</p>
          ) : (
            <div className="mt-8 grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-6">
              {result.data.items.map((series, index) => (
                <SeriesCard key={series.id} series={series} priority={index < 4} />
              ))}
            </div>
          )}
        </>
      )}
    </div>
  )
}
