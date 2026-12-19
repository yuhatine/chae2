import type { ReactNode } from 'react'
import { Link } from '@/i18n/navigation'

export function SectionHeading({
  kicker,
  title,
  actionHref,
  actionLabel
}: {
  kicker?: string
  title: string
  actionHref?: string
  actionLabel?: string
}) {
  return (
    <div className="section-heading flex flex-wrap items-end justify-between gap-x-4 gap-y-1 border-b border-border pb-3">
      <div>
        {kicker ? <p className="section-kicker mb-1">{kicker}</p> : null}
        <h2 className="font-display text-2xl leading-tight text-foreground sm:text-[1.7rem]">
          {title}
        </h2>
      </div>
      {actionHref && actionLabel ? (
        <Link
          href={actionHref}
          className="text-sm font-medium text-accent underline-offset-4 hover:underline"
        >
          {actionLabel}
        </Link>
      ) : null}
    </div>
  )
}

export function SectionShell({ children, className }: { children: ReactNode; className?: string }) {
  return <section className={className}>{children}</section>
}
