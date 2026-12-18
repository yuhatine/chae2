import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import { EmptyState, ErrorState } from '@/components/states/async-state'
import {
  DiscoveryGrid,
  HeroSection,
  LatestList,
  PopularList
} from '@/components/home/home-sections'

interface DiscoverPageProps {
  params: Promise<{ locale: string }>
}

export async function generateMetadata({ params }: DiscoverPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'home' })
  return {
    title: t('title'),
    alternates: { canonical: './' }
  }
}

export default async function DiscoverPage({ params }: DiscoverPageProps) {
  const { locale } = await params
  setRequestLocale(locale)

  const [home, collections] = await Promise.all([
    serverApi.home(10),
    serverApi.recommendationLists()
  ])
  const t = await getTranslations('home')

  if (!home.ok) {
    return (
      <div className="container-content py-12">
        <ErrorState error={home.error} />
      </div>
    )
  }

  const data = home.data

  return (
    <div className="container-content space-y-12 py-8 sm:py-12">
      <section className="border-b border-border pb-6">
        <h1 className="font-display text-4xl leading-[1.05] text-balance sm:text-5xl">
          {t('title')}
        </h1>
        <p className="mt-3 max-w-xl text-[0.95rem] leading-relaxed text-pretty text-muted-foreground">
          {t('intro')}
        </p>
      </section>

      {data.hero.length > 0 ? (
        <HeroSection items={data.hero} locale={locale} />
      ) : (
        <EmptyState
          title={t('emptyHero')}
          body={t('intro')}
          actionHref="/search"
          actionLabel={t('browseCatalog')}
        />
      )}

      <DiscoveryGrid
        kicker={t('recommendations')}
        title={t('recommendations')}
        items={data.recommendations}
        href="/recommendations"
        actionLabel={
          collections.ok && collections.data.length > 0 ? t('viewCollections') : undefined
        }
      />

      <PopularList items={data.popularDaily} locale={locale} />

      <DiscoveryGrid kicker={t('projects')} title={t('projects')} items={data.projects} />

      <LatestList items={data.latestUpdates} locale={locale} />
    </div>
  )
}
