'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { Select } from '@/components/ui/select'
import { SettingRow } from './setting-row'

export function AppearanceSection() {
  const t = useTranslations('settings')
  const common = useTranslations('common')
  const visualStyle = usePreferencesStore((state) => state.visualStyle)
  const theme = usePreferencesStore((state) => state.theme)
  const surface = usePreferencesStore((state) => state.surface)
  const textScale = usePreferencesStore((state) => state.textScale)
  const update = usePreferencesStore((state) => state.update)

  const styleOptions = [
    {
      value: 'monochrome',
      title: t('styleMonochrome'),
      description: t('styleMonochromeDescription')
    },
    {
      value: 'neobrutalism',
      title: t('styleNeobrutalism'),
      description: t('styleNeobrutalismDescription')
    }
  ] as const

  return (
    <div>
      <fieldset className="border-b border-border py-4 last:border-b-0">
        <legend className="text-sm font-medium text-foreground">{t('visualStyle')}</legend>
        <p className="mt-0.5 text-sm leading-relaxed text-muted-foreground">
          {t('visualStyleDescription')}
        </p>
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          {styleOptions.map((option) => {
            const selected = visualStyle === option.value
            return (
              <label
                key={option.value}
                data-selected={selected}
                className="style-option flex items-start gap-3 rounded-sm border border-border bg-surface p-4"
              >
                <input
                  type="radio"
                  name="visualStyle"
                  value={option.value}
                  checked={selected}
                  onChange={() => update({ visualStyle: option.value })}
                  className="mt-1 h-4 w-4 accent-[var(--accent)]"
                />
                <span>
                  <span className="block text-sm font-semibold text-foreground">
                    {option.title}
                    {selected ? (
                      <span className="ml-2 text-xs font-medium text-muted-foreground">
                        {t('styleSelected')}
                      </span>
                    ) : null}
                  </span>
                  <span className="mt-1 block text-xs leading-relaxed text-muted-foreground">
                    {option.description}
                  </span>
                </span>
              </label>
            )
          })}
        </div>
      </fieldset>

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
