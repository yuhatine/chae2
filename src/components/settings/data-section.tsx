'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { Switch } from '@/components/ui/switch'
import { Select } from '@/components/ui/select'
import { SettingRow } from './setting-row'

export function DataSection() {
  const t = useTranslations('settings')
  const common = useTranslations('common')
  const dataSaver = usePreferencesStore((state) => state.dataSaver)
  const prefetch = usePreferencesStore((state) => state.prefetch)
  const update = usePreferencesStore((state) => state.update)

  const prefetchLabel: Record<number, string> = {
    0: t('prefetchNone'),
    1: t('prefetchOne'),
    2: t('prefetchTwo'),
    3: t('prefetchThree')
  }

  return (
    <div>
      <SettingRow label={common('dataSaver')} description={t('dataSaverDescription')}>
        <Switch
          checked={dataSaver}
          onCheckedChange={(checked) => update({ dataSaver: checked })}
          aria-label={common('dataSaver')}
        />
      </SettingRow>

      <SettingRow
        label={t('prefetch')}
        description={t('prefetchDescription')}
        htmlFor="setting-prefetch"
      >
        <Select
          id="setting-prefetch"
          value={String(dataSaver ? 0 : prefetch)}
          disabled={dataSaver}
          onChange={(event) => {
            const value = Number(event.target.value)
            if (value === 0 || value === 1 || value === 2 || value === 3) {
              update({ prefetch: value })
            }
          }}
        >
          {[0, 1, 2, 3].map((value) => (
            <option key={value} value={value}>
              {prefetchLabel[value]}
            </option>
          ))}
        </Select>
      </SettingRow>
    </div>
  )
}
