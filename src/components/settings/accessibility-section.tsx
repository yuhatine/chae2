'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { Select } from '@/components/ui/select'
import { SettingRow } from './setting-row'

export function AccessibilitySection() {
  const t = useTranslations('settings')
  const reducedMotion = usePreferencesStore((state) => state.reducedMotion)
  const contrast = usePreferencesStore((state) => state.contrast)
  const update = usePreferencesStore((state) => state.update)

  return (
    <div>
      <SettingRow
        label={t('reducedMotion')}
        description={t('reducedMotionDescription')}
        htmlFor="setting-motion"
      >
        <Select
          id="setting-motion"
          value={reducedMotion}
          onChange={(event) => {
            const value = event.target.value
            if (value === 'system' || value === 'always') update({ reducedMotion: value })
          }}
        >
          <option value="system">{t('system')}</option>
          <option value="always">{t('always')}</option>
        </Select>
      </SettingRow>

      <SettingRow
        label={t('contrast')}
        description={t('contrastDescription')}
        htmlFor="setting-contrast"
      >
        <Select
          id="setting-contrast"
          value={contrast}
          onChange={(event) =>
            update({ contrast: event.target.value === 'strong' ? 'strong' : 'normal' })
          }
        >
          <option value="normal">{t('contrastNormal')}</option>
          <option value="strong">{t('contrastStrong')}</option>
        </Select>
      </SettingRow>

      <SettingRow label={t('focusGuidance')} description={t('focusGuidanceDescription')}>
        <p className="text-sm text-muted-foreground">
          <kbd className="rounded-xs border border-border bg-surface-alt px-1.5 py-0.5 text-xs">
            Tab
          </kbd>
        </p>
      </SettingRow>
    </div>
  )
}
