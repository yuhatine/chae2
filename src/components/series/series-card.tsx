import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'
import type { Series } from '@/lib/api/contracts'
import { CoverImage } from './cover-image'

interface SeriesCardProps {
  series: Series
  priority?: boolean
  position?: number
  showDescription?: boolean
}

export async function SeriesCard({ series, priority, position, showDescription }: SeriesCardProps) {
  const t = await getTranslations('series')
  const a11y = await getTranslations('a11y')
  const latest = series.latestChapter?.number
  const meta = [series.format, series.status].filter(Boolean).join(' · ')

  return (
    <article className="group min-w-0">
      <Link href={`/series/${series.id}`} className="block focus-visible:rounded-sm">
        <div className="cover-frame">
          <CoverImage
            src={series.cover}
            title={series.title}
            alt={a11y('coverOf', { title: series.title })}
            priority={priority}
            sizes="(max-width: 640px) 45vw, (max-width: 1024px) 30vw, 220px"
            className="transition-transform duration-200 group-hover:scale-[1.015]"
          />
          {position !== undefined ? (
            <span className="tabular absolute top-2 left-2 rounded-xs bg-background/90 px-1.5 py-0.5 text-xs font-semibold text-foreground">
              {position}
            </span>
          ) : null}
        </div>
        <h3 className="mt-2.5 line-clamp-2 text-[0.95rem] leading-snug font-medium text-foreground group-hover:text-accent">
          {series.title}
        </h3>
      </Link>
      <p className="mt-1 line-clamp-1 text-xs text-muted-foreground">
        {meta || t('type')}
        {latest !== undefined && latest !== null
          ? ` · ${t('chapterLabel', { number: String(latest) })}`
          : ''}
      </p>
      {showDescription && series.description ? (
        <p className="mt-1.5 line-clamp-2 text-sm leading-relaxed text-muted-foreground">
          {series.description}
        </p>
      ) : null}
    </article>
  )
}
