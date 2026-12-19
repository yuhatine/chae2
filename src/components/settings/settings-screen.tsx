'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { SettingsSection } from './setting-row'
import { AppearanceSection } from './appearance-section'
import { LanguageSection } from './language-section'
import { ReaderSection } from './reader-section'
import { DataSection } from './data-section'
import { LibrarySection } from './library-section'
import { AccessibilitySection } from './accessibility-section'
import { PrivacySection } from './privacy-section'

export function SettingsScreen({ locale }: { locale: string }) {
  const t = useTranslations('settings')
  const hydrated = usePreferencesStore((state) => state.hydrated)

  const sections = [
    { id: 'appearance', title: t('appearance') },
    { id: 'language', title: t('language') },
    { id: 'reader', title: t('reader') },
    { id: 'images-data', title: t('imagesData') },
    { id: 'library', title: t('library') },
    { id: 'accessibility', title: t('accessibility') },
    { id: 'privacy', title: t('privacy') }
  ]

  if (!hydrated) {
    return (
      <div className="space-y-6" aria-busy="true">
        <div className="skeleton h-8 w-40" />
        <div className="skeleton h-56 w-full" />
        <div className="skeleton h-40 w-full" />
      </div>
    )
  }

  return (
    <div className="grid gap-10 lg:grid-cols-[14rem_minmax(0,1fr)]">
      <nav aria-label={t('title')} className="settings-nav lg:sticky lg:top-6 lg:self-start">
        <ul className="flex flex-wrap gap-x-4 gap-y-1 lg:flex-col lg:gap-y-1">
          {sections.map((section) => (
            <li key={section.id}>
              <a
                href={`#${section.id}`}
                className="settings-nav-link inline-flex min-h-9 items-center rounded-sm px-1 text-sm font-medium text-muted-foreground hover:text-foreground"
              >
                {section.title}
              </a>
            </li>
          ))}
        </ul>
      </nav>

      <div className="max-w-3xl space-y-12">
        <SettingsSection
          id="appearance"
          title={t('appearance')}
          description={t('appearanceDescription')}
        >
          <AppearanceSection />
        </SettingsSection>

        <SettingsSection id="language" title={t('language')} description={t('languageDescription')}>
          <LanguageSection />
        </SettingsSection>

        <SettingsSection id="reader" title={t('reader')} description={t('readerDescription')}>
          <ReaderSection />
        </SettingsSection>

        <SettingsSection
          id="images-data"
          title={t('imagesData')}
          description={t('imagesDataDescription')}
        >
          <DataSection />
        </SettingsSection>

        <SettingsSection id="library" title={t('library')} description={t('libraryDescription')}>
          <LibrarySection locale={locale} />
        </SettingsSection>

        <SettingsSection
          id="accessibility"
          title={t('accessibility')}
          description={t('accessibilityDescription')}
        >
          <AccessibilitySection />
        </SettingsSection>

        <SettingsSection id="privacy" title={t('privacy')} description={t('privacyDescription')}>
          <PrivacySection locale={locale} />
        </SettingsSection>
      </div>
    </div>
  )
}
