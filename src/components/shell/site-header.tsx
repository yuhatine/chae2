import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'
import { LocaleSwitcher } from './locale-switcher'
import { MobileNav } from './mobile-nav'
import { NavLinks } from './nav-links'
import { ThemeToggle } from './theme-toggle'

export async function SiteHeader() {
  const t = await getTranslations('nav')
  const common = await getTranslations('common')

  return (
    <header className="site-header border-b border-border">
      <div className="container-content flex min-h-16 items-center justify-between gap-4 py-2">
        <Link
          href="/"
          className="font-display text-2xl leading-none tracking-tight text-foreground"
          aria-label={`${common('appName')}: ${common('tagline')}`}
        >
          Chae<span className="text-accent">.</span>
        </Link>

        <nav aria-label={t('primary')} className="hidden md:block">
          <NavLinks />
        </nav>

        <div className="flex items-center gap-1 md:gap-2">
          <Link
            href="/search"
            className="inline-flex min-h-11 items-center rounded-sm px-2 text-sm font-medium text-muted-foreground hover:bg-surface-alt hover:text-foreground md:hidden"
          >
            {t('search')}
          </Link>
          <div className="hidden items-center gap-1 md:flex">
            <ThemeToggle />
            <div className="ml-1">
              <LocaleSwitcher />
            </div>
          </div>
          <MobileNav />
        </div>
      </div>
    </header>
  )
}
