'use client'

import { useTranslations } from 'next-intl'
import { LocaleSwitcher } from '@/components/shell/locale-switcher'
import { SettingRow } from './setting-row'

export function LanguageSection() {
  const t = useTranslations('settings')
  return (
    <SettingRow
      label={t('language')}
      description={t('languageDescription')}
      htmlFor="language-select"
    >
      <LocaleSwitcher id="language-select" />
    </SettingRow>
  )
}
