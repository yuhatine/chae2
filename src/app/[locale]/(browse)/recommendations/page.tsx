import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import { Link } from '@/i18n/navigation'
import { ErrorState } from '@/components/states/async-state'

interface RecommendationsPageProps {
  params: Promise<{ locale: string }>
}

export async function generateMetadata({ params }: RecommendationsPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'recommendations' })
  return { title: t('title'), description: t('description'), alternates: { canonical: './' } }
}

export default async function RecommendationsPage({ params }: RecommendationsPageProps) {
  const { locale } = await params
  setRequestLocale(locale)
  const t = await getTranslations('recommendations')
  const result = await serverApi.recommendationLists()

  return (
    <div className="container-content py-8 sm:py-12">
      <header className="border-b border-border pb-6">
        <h1 className="page-title font-display text-4xl leading-tight sm:text-5xl">{t('title')}</h1>
        <p className="mt-3 max-w-xl text-[0.95rem] leading-relaxed text-muted-foreground">
          {t('description')}
        </p>
      </header>

      {!result.ok ? (
        <div className="mt-8">
          <ErrorState error={result.error} />
        </div>
      ) : result.data.length === 0 ? (
        <div className="mt-8 rounded-sm border border-dashed border-border px-6 py-10 text-center">
          <h2 className="font-display text-2xl">{t('emptyTitle')}</h2>
          <p className="mt-2 text-sm text-muted-foreground">{t('emptyBody')}</p>
        </div>
      ) : (
        <ul className="mt-4">
          {result.data.map((collection) => (
            <li key={collection.slug}>
              <Link
                href={`/recommendations/${collection.slug}`}
                className="group grid gap-1 border-b border-border py-5 sm:grid-cols-[minmax(0,1fr)_auto] sm:items-center sm:gap-6"
              >
                <div>
                  <h2 className="font-display text-2xl text-foreground group-hover:text-accent">
                    {collection.name}
                  </h2>
                  {collection.description ? (
                    <p className="mt-1 max-w-2xl text-sm leading-relaxed text-muted-foreground">
                      {collection.description}
                    </p>
                  ) : null}
                </div>
                <span className="tabular text-sm text-muted-foreground">
                  {t('items', { count: collection.itemCount })}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
