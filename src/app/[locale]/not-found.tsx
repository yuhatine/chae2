import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'

export default async function NotFound() {
  const t = await getTranslations('errors')
  return (
    <main id="main" className="container-content py-16">
      <div className="state-panel mx-auto max-w-xl border border-border p-6 sm:p-10">
        <p className="page-title font-display text-5xl text-accent">404</p>
        <h1 className="mt-2 font-display text-3xl font-extrabold">{t('notFoundTitle')}</h1>
        <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{t('notFoundBody')}</p>
        <Link
          href="/"
          className="mt-6 inline-flex min-h-10 items-center rounded-sm bg-accent px-4 text-sm font-medium text-accent-foreground hover:bg-accent-hover"
        >
          {t('goHome')}
        </Link>
      </div>
    </main>
  )
}
