'use client'

import { useRouter } from 'next/navigation'
import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { Button } from '@/components/ui/button'
import type { ApiError } from '@/lib/api/errors'
import { errorMessageKey, errorTitleKey } from '@/lib/api/errors'

export function ErrorState({
  error,
  onRetry,
  compact = false
}: {
  error: ApiError
  onRetry?: () => void
  compact?: boolean
}) {
  const t = useTranslations()
  const common = useTranslations('common')
  const router = useRouter()

  const retry = onRetry ?? (() => router.refresh())

  return (
    <div
      role="alert"
      className={
        compact
          ? 'border-l-2 border-destructive bg-surface-alt px-4 py-3 text-sm'
          : 'state-panel mx-auto max-w-xl rounded-sm border border-border bg-surface px-6 py-8 text-center'
      }
    >
      <h2 className={compact ? 'font-sans text-base font-semibold' : 'font-display text-2xl'}>
        {t(errorTitleKey(error))}
      </h2>
      <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
        {t(errorMessageKey(error))}
      </p>
      <div
        className={
          compact ? 'mt-3 flex flex-wrap gap-2' : 'mt-5 flex flex-wrap justify-center gap-2'
        }
      >
        <Button variant="secondary" size="sm" onClick={retry}>
          {common('retry')}
        </Button>
        {!compact ? (
          <Link
            href="/"
            className="inline-flex min-h-8 items-center rounded-sm px-3 text-sm font-medium text-foreground underline-offset-4 hover:underline"
          >
            {t('errors.goHome')}
          </Link>
        ) : null}
      </div>
    </div>
  )
}

export function EmptyState({
  title,
  body,
  actionHref,
  actionLabel
}: {
  title: string
  body: string
  actionHref?: string
  actionLabel?: string
}) {
  return (
    <div className="state-panel rounded-sm border border-dashed border-border bg-surface px-6 py-10 text-center">
      <h2 className="font-display text-2xl">{title}</h2>
      <p className="mx-auto mt-2 max-w-md text-sm leading-relaxed text-muted-foreground">{body}</p>
      {actionHref && actionLabel ? (
        <Link
          href={actionHref}
          className="mt-5 inline-flex min-h-10 items-center rounded-sm bg-accent px-4 text-sm font-medium text-accent-foreground hover:bg-accent-hover"
        >
          {actionLabel}
        </Link>
      ) : null}
    </div>
  )
}
