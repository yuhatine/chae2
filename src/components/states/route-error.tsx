'use client'

import { useEffect } from 'react'
import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { Button } from '@/components/ui/button'

export function RouteError({
  error,
  reset
}: {
  error: Error & { digest?: string }
  reset: () => void
}) {
  const t = useTranslations('errors')
  const common = useTranslations('common')

  useEffect(() => {
    // Log only the error name to avoid leaking internal details.
    console.error('Route error:', error.name)
  }, [error])

  return (
    <div className="container-content py-16">
      <div className="state-panel mx-auto max-w-xl rounded-sm border border-border bg-surface px-6 py-8 text-center">
        <h1 className="font-display text-3xl">{t('errorTitle')}</h1>
        <p className="mt-2 text-sm leading-relaxed text-muted-foreground">{t('errorBody')}</p>
        <div className="mt-5 flex flex-wrap justify-center gap-2">
          <Button variant="secondary" onClick={reset}>
            {common('retry')}
          </Button>
          <Link
            href="/"
            className="inline-flex min-h-10 items-center rounded-sm px-3 text-sm font-medium underline-offset-4 hover:underline"
          >
            {t('goHome')}
          </Link>
        </div>
      </div>
    </div>
  )
}
