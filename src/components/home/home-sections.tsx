import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'
import type { Series } from '@/lib/api/contracts'
import { formatDate, formatNumber } from '@/lib/utils'
import { CoverImage } from '@/components/series/cover-image'
import { SeriesCard } from '@/components/series/series-card'
import { SeriesRow } from '@/components/series/series-row'
import { SectionHeading } from '@/components/section-heading'

export async function HeroSection({ items, locale }: { items: Series[]; locale: string }) {
  const t = await getTranslations('home')
  const seriesT = await getTranslations('series')
  const a11y = await getTranslations('a11y')

  if (items.length === 0) {
    return <p className="text-sm text-muted-foreground">{t('emptyHero')}</p>
  }

  const [lead, ...rest] = items
  if (!lead) return null
  const leadLatest = lead.latestChapter?.number

  return (
    <div className="grid gap-8 lg:grid-cols-[minmax(0,1.02fr)_minmax(0,0.98fr)] lg:gap-12">
      <article>
        <Link href={`/series/${lead.id}`} className="group block">
          <div className="cover-frame max-h-[34rem] overflow-hidden rounded-sm">
            <CoverImage
              src={lead.cover}
              title={lead.title}
              alt={a11y('coverOf', { title: lead.title })}
              priority
              sizes="(max-width: 1024px) 100vw, 42vw"
              className="h-full w-full object-cover"
            />
          </div>
          <div className="mt-4">
            <p className="section-kicker">{t('lead')}</p>
            <h2 className="mt-1 font-display text-3xl leading-[1.08] text-balance text-foreground group-hover:text-accent sm:text-4xl">
              {lead.title}
            </h2>
            {lead.description ? (
              <p className="mt-3 line-clamp-3 max-w-xl text-[0.95rem] leading-relaxed text-muted-foreground">
                {lead.description}
              </p>
            ) : null}
            <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground">
              {lead.format ? <span>{lead.format}</span> : null}
              {lead.status ? <span>{lead.status}</span> : null}
              {lead.updatedAt ? <span>{formatDate(lead.updatedAt, locale)}</span> : null}
              {leadLatest !== undefined && leadLatest !== null ? (
                <span>{seriesT('chapterLabel', { number: String(leadLatest) })}</span>
              ) : null}
            </div>
          </div>
        </Link>
      </article>

      <div className="lg:pt-2">
        {rest.length > 0 ? (
          <ul>
            {rest.slice(0, 4).map((item) => (
              <SeriesRow key={item.id} series={item} />
            ))}
          </ul>
        ) : null}
        <div className="mt-5">
          <Link
            href="/popular"
            className="text-sm font-medium text-accent underline-offset-4 hover:underline"
          >
            {t('viewPopular')}
          </Link>
        </div>
      </div>
    </div>
  )
}

export async function DiscoveryGrid({
  title,
  kicker,
  items,
  href,
  actionLabel
}: {
  title: string
  kicker?: string
  items: Series[]
  href?: string
  actionLabel?: string
}) {
  const t = await getTranslations('home')
  if (items.length === 0) {
    return (
      <section>
        <SectionHeading kicker={kicker} title={title} />
        <p className="mt-4 text-sm text-muted-foreground">{t('emptySection')}</p>
      </section>
    )
  }

  return (
    <section>
      <SectionHeading kicker={kicker} title={title} actionHref={href} actionLabel={actionLabel} />
      <div className="mt-5 grid grid-cols-2 gap-x-4 gap-y-7 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-6">
        {items.slice(0, 12).map((series, index) => (
          <SeriesCard key={series.id} series={series} priority={index < 2} />
        ))}
      </div>
    </section>
  )
}

export async function PopularList({ items, locale }: { items: Series[]; locale: string }) {
  const t = await getTranslations('home')
  const seriesT = await getTranslations('series')
  const a11y = await getTranslations('a11y')

  return (
    <section>
      <SectionHeading
        kicker={t('popular')}
        title={t('popular')}
        actionHref="/popular"
        actionLabel={t('viewPopular')}
      />
      {items.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">{t('emptySection')}</p>
      ) : (
        <ol className="mt-1">
          {items.slice(0, 8).map((series, index) => (
            <li key={series.id}>
              <Link
                href={`/series/${series.id}`}
                className="group grid grid-cols-[2rem_3rem_minmax(0,1fr)_auto] items-center gap-3 border-b border-border py-3 last:border-b-0 sm:grid-cols-[2.5rem_3.5rem_minmax(0,1fr)_auto]"
              >
                <span className="tabular font-display text-xl text-muted-foreground">
                  {String(index + 1).padStart(2, '0')}
                </span>
                <div className="cover-frame w-12 sm:w-14">
                  <CoverImage
                    src={series.cover}
                    title={series.title}
                    alt={a11y('coverOf', { title: series.title })}
                    sizes="56px"
                  />
                </div>
                <div className="min-w-0">
                  <h3 className="line-clamp-1 text-[0.95rem] font-medium text-foreground group-hover:text-accent">
                    {series.title}
                  </h3>
                  <p className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">
                    {[series.format, series.status].filter(Boolean).join(' · ')}
                  </p>
                </div>
                {typeof series.views === 'number' ? (
                  <span className="tabular hidden text-xs text-muted-foreground sm:block">
                    <span className="mr-1">{seriesT('views')}</span>
                    {formatNumber(series.views, locale)}
                  </span>
                ) : null}
              </Link>
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}

export async function LatestList({ items, locale }: { items: Series[]; locale: string }) {
  const t = await getTranslations('home')
  const seriesT = await getTranslations('series')
  const a11y = await getTranslations('a11y')

  return (
    <section>
      <SectionHeading
        kicker={t('latest')}
        title={t('latest')}
        actionHref="/search?sort=latest&sort_order=desc"
        actionLabel={t('browseCatalog')}
      />
      {items.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">{t('emptySection')}</p>
      ) : (
        <ul className="mt-1">
          {items.slice(0, 8).map((series) => {
            const released = formatDate(series.latestChapter?.releasedAt, locale)
            return (
              <li key={series.id}>
                <Link
                  href={`/series/${series.id}`}
                  className="group flex items-center gap-4 border-b border-border py-3 last:border-b-0"
                >
                  <div className="cover-frame w-12 shrink-0 sm:w-14">
                    <CoverImage
                      src={series.cover}
                      title={series.title}
                      alt={a11y('coverOf', { title: series.title })}
                      sizes="56px"
                    />
                  </div>
                  <div className="min-w-0 flex-1">
                    <h3 className="line-clamp-1 text-[0.95rem] font-medium text-foreground group-hover:text-accent">
                      {series.title}
                    </h3>
                    <p className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">
                      {series.latestChapter?.number !== undefined &&
                      series.latestChapter?.number !== null
                        ? seriesT('chapterLabel', { number: String(series.latestChapter.number) })
                        : seriesT('details')}
                    </p>
                  </div>
                  {released ? (
                    <span className="hidden shrink-0 text-xs text-muted-foreground sm:block">
                      {released}
                    </span>
                  ) : null}
                </Link>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
