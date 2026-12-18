'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { Select } from '@/components/ui/select'
import { SettingRow } from './setting-row'

export function AppearanceSection() {
  const t = useTranslations('settings')
  const common = useTranslations('common')
  const theme = usePreferencesStore((state) => state.theme)
  const surface = usePreferencesStore((state) => state.surface)
  const textScale = usePreferencesStore((state) => state.textScale)
  const update = usePreferencesStore((state) => state.update)

  return (
    <div>
      <SettingRow label={t('theme')} description={t('themeDescription')} htmlFor="setting-theme">
        <Select
          id="setting-theme"
          value={theme}
          onChange={(event) => {
            const value = event.target.value
            if (value === 'light' || value === 'dark' || value === 'system') {
              update({ theme: value })
            }
          }}
        >
          <option value="system">{common('themeSystem')}</option>
          <option value="light">{common('themeLight')}</option>
          <option value="dark">{common('themeDark')}</option>
        </Select>
      </SettingRow>

      <SettingRow
        label={t('readingSurface')}
        description={t('readingSurfaceDescription')}
        htmlFor="setting-surface"
      >
        <Select
          id="setting-surface"
          value={surface}
          onChange={(event) => update({ surface: event.target.value === 'ink' ? 'ink' : 'paper' })}
        >
          <option value="paper">{t('paper')}</option>
          <option value="ink">{t('ink')}</option>
        </Select>
      </SettingRow>

      <SettingRow
        label={t('typographyScale')}
        description={t('typographyScaleDescription')}
        htmlFor="setting-scale"
      >
        <Select
          id="setting-scale"
          value={String(textScale)}
          onChange={(event) => {
            const value = Number(event.target.value)
            if (value === 100 || value === 112.5 || value === 125) {
              update({ textScale: value })
            }
          }}
        >
          <option value="100">100%</option>
          <option value="112.5">112.5%</option>
          <option value="125">125%</option>
        </Select>
      </SettingRow>
    </div>
  )
}
