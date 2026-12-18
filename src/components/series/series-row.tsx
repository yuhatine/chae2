import type { Series } from '@/lib/api/contracts'
import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'
import { CoverImage } from './cover-image'

export async function SeriesRow({ series }: { series: Series }) {
  const t = await getTranslations('series')
  const a11y = await getTranslations('a11y')
  const latest = series.latestChapter?.number
  const meta = [series.format, series.status].filter(Boolean).join(' · ')

  return (
    <li>
      <Link
        href={`/series/${series.id}`}
        className="group flex items-center gap-4 border-b border-border py-3 last:border-b-0 focus-visible:rounded-sm"
      >
        <div className="cover-frame w-16 shrink-0 sm:w-18">
          <CoverImage
            src={series.cover}
            title={series.title}
            alt={a11y('coverOf', { title: series.title })}
            sizes="72px"
          />
        </div>
        <div className="min-w-0">
          <h3 className="line-clamp-1 text-[0.95rem] font-medium text-foreground group-hover:text-accent">
            {series.title}
          </h3>
          <p className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">
            {meta}
            {latest !== undefined && latest !== null
              ? ` · ${t('chapterLabel', { number: String(latest) })}`
              : ''}
          </p>
        </div>
      </Link>
    </li>
  )
}
