import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import type { PopularPeriod } from '@/lib/api/contracts'
import { PopularBrowser } from '@/components/popular/popular-browser'
import { ErrorState } from '@/components/states/async-state'
import { Link } from '@/i18n/navigation'

const PERIODS: PopularPeriod[] = ['daily', 'weekly', 'all_time']

interface PopularPageProps {
  params: Promise<{ locale: string }>
  searchParams: Promise<Record<string, string | string[] | undefined>>
}

export async function generateMetadata({ params }: PopularPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'popular' })
  return { title: t('title'), description: t('description'), alternates: { canonical: './' } }
}

export default async function PopularPage({ params, searchParams }: PopularPageProps) {
  const { locale } = await params
  const raw = await searchParams
  setRequestLocale(locale)

  const requested = Array.isArray(raw.period) ? raw.period[0] : raw.period
  const period: PopularPeriod = PERIODS.includes(requested as PopularPeriod)
    ? (requested as PopularPeriod)
    : 'daily'

  const t = await getTranslations('popular')
  const common = await getTranslations('common')
  const list = await serverApi.popular(period, undefined, 24)

  if (!list.ok) {
    return (
      <div className="container-content py-12">
        <h1 className="page-title font-display text-4xl sm:text-5xl">{t('title')}</h1>
        <div className="mt-8">
          <ErrorState error={list.error} />
        </div>
      </div>
    )
  }

  const periodLabel: Record<PopularPeriod, string> = {
    daily: t('daily'),
    weekly: t('weekly'),
    all_time: t('allTime')
  }

  return (
    <div className="container-content py-8 sm:py-12">
      <header className="border-b border-border pb-6">
        <h1 className="page-title font-display text-4xl leading-tight sm:text-5xl">{t('title')}</h1>
        <p className="mt-3 max-w-xl text-[0.95rem] leading-relaxed text-muted-foreground">
          {t('description')}
        </p>
      </header>

      <nav aria-label={t('title')} className="mt-6 flex flex-wrap gap-1">
        {PERIODS.map((item) => {
          const active = item === period
          return (
            <Link
              key={item}
              href={item === 'daily' ? '/popular' : `/popular?period=${item}`}
              aria-current={active ? 'page' : undefined}
              className={`inline-flex min-h-10 items-center rounded-sm px-3 text-sm font-medium ${
                active
                  ? 'bg-foreground text-background'
                  : 'text-muted-foreground hover:bg-surface-alt hover:text-foreground'
              }`}
            >
              {periodLabel[item]}
            </Link>
          )
        })}
      </nav>

      <section aria-live="polite" className="mt-8">
        <PopularBrowser
          period={period}
          initialItems={list.data.items}
          initialCursor={list.data.pagination.nextCursor ?? null}
          initialHasNext={list.data.pagination.hasNext && Boolean(list.data.pagination.nextCursor)}
        />
        <p className="mt-8 text-xs text-muted-foreground">{common('localOnly')}</p>
      </section>
    </div>
  )
}
