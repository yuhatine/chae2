'use client'

import { useTranslations } from 'next-intl'
import { Link, usePathname } from '@/i18n/navigation'

const items = [
  { key: 'discover', href: '/' },
  { key: 'search', href: '/search' },
  { key: 'library', href: '/library' },
  { key: 'settings', href: '/settings' }
] as const

export function NavLinks({ onNavigate }: { onNavigate?: () => void }) {
  const t = useTranslations('nav')
  const pathname = usePathname()

  return (
    <ul className="flex flex-col gap-1 md:flex-row md:items-center md:gap-1">
      {items.map((item) => {
        const active =
          item.href === '/'
            ? pathname === '/'
            : pathname === item.href || pathname.startsWith(`${item.href}/`)
        return (
          <li key={item.key}>
            <Link
              href={item.href}
              onClick={onNavigate}
              aria-current={active ? 'page' : undefined}
              className={`nav-link flex min-h-10 items-center rounded-sm px-3 text-sm font-medium transition-colors ${
                active
                  ? 'bg-surface-alt text-foreground'
                  : 'text-muted-foreground hover:bg-surface-alt hover:text-foreground'
              }`}
            >
              {t(item.key)}
            </Link>
          </li>
        )
      })}
    </ul>
  )
}
