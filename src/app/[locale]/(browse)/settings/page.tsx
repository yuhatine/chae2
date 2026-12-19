import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { SettingsScreen } from '@/components/settings/settings-screen'

interface SettingsPageProps {
  params: Promise<{ locale: string }>
}

export async function generateMetadata({ params }: SettingsPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'settings' })
  return { title: t('title'), description: t('description'), alternates: { canonical: './' } }
}

export default async function SettingsPage({ params }: SettingsPageProps) {
  const { locale } = await params
  setRequestLocale(locale)
  const t = await getTranslations('settings')

  return (
    <div className="container-content py-8 sm:py-12">
      <header className="border-b border-border pb-6">
        <h1 className="page-title font-display text-4xl leading-tight sm:text-5xl">{t('title')}</h1>
        <p className="mt-3 max-w-2xl text-[0.95rem] leading-relaxed text-muted-foreground">
          {t('description')}
        </p>
        <p className="mt-2 text-xs text-muted-foreground">{t('saveStatus')}</p>
      </header>
      <div className="mt-8">
        <SettingsScreen locale={locale} />
      </div>
    </div>
  )
}
