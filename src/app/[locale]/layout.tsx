import type { Metadata, Viewport } from 'next'
import type { ReactNode } from 'react'
import { NextIntlClientProvider, hasLocale } from 'next-intl'
import { getMessages, getTranslations, setRequestLocale } from 'next-intl/server'
import { notFound } from 'next/navigation'
import '@/styles/globals.css'
import { routing, type AppLocale } from '@/i18n/routing'
import { PreferencesProvider } from '@/components/providers/preferences-provider'
import { LibraryRefreshProvider } from '@/components/providers/library-refresh-provider'
import { OfflineBanner } from '@/components/shell/offline-banner'
import { themeInitScript } from '@/lib/theme-script'

interface LocaleLayoutProps {
  children: ReactNode
  params: Promise<{ locale: string }>
}

export const viewport: Viewport = {
  colorScheme: 'light dark',
  themeColor: [
    { media: '(prefers-color-scheme: light)', color: '#f6f1e6' },
    { media: '(prefers-color-scheme: dark)', color: '#161310' }
  ]
}

export function generateStaticParams() {
  return routing.locales.map((locale) => ({ locale }))
}

export async function generateMetadata({
  params
}: {
  params: Promise<{ locale: string }>
}): Promise<Metadata> {
  const { locale } = await params
  if (!hasLocale(routing.locales, locale)) {
    return {}
  }
  const t = await getTranslations({ locale, namespace: 'common' })
  return {
    title: t('appName'),
    description: t('tagline'),
    applicationName: t('appName'),
    alternates: { canonical: './' }
  }
}

export default async function LocaleLayout({ children, params }: LocaleLayoutProps) {
  const { locale } = await params
  if (!hasLocale(routing.locales, locale)) {
    notFound()
  }
  const appLocale = locale as AppLocale
  setRequestLocale(appLocale)

  const [messages, skip] = await Promise.all([
    getMessages(),
    getTranslations({ locale: appLocale, namespace: 'common' })
  ])

  return (
    <html lang={appLocale} data-theme="light" data-surface="paper" suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: themeInitScript }} />
      </head>
      <body>
        <NextIntlClientProvider messages={messages} locale={appLocale} timeZone="UTC">
          <PreferencesProvider>
            <LibraryRefreshProvider />
            <a className="skip-link" href="#main">
              {skip('skipToContent')}
            </a>
            <OfflineBanner />
            <main id="main">{children}</main>
          </PreferencesProvider>
        </NextIntlClientProvider>
      </body>
    </html>
  )
}
