'use client'

import { useTranslations } from 'next-intl'
import { Link } from '@/i18n/navigation'
import { usePreferencesStore } from '@/state/preferences'
import { useLibraryStore } from '@/state/library'
import { runLibraryRefresh } from '@/lib/library/refresh'
import { formatDate } from '@/lib/utils'
import { Switch } from '@/components/ui/switch'
import { Select } from '@/components/ui/select'
import { Button } from '@/components/ui/button'
import { SettingRow } from './setting-row'

export function LibrarySection({ locale }: { locale: string }) {
  const t = useTranslations('settings')
  const libraryT = useTranslations('library')
  const autoRefresh = usePreferencesStore((state) => state.libraryAutoRefresh)
  const interval = usePreferencesStore((state) => state.refreshIntervalMinutes)
  const update = usePreferencesStore((state) => state.update)
  const refresh = useLibraryStore((state) => state.refresh)

  const intervalLabel: Record<number, string> = {
    15: t('minutes', { count: 15 }),
    30: t('minutes', { count: 30 }),
    60: t('oneHour'),
    180: t('threeHours')
  }

  let statusText = libraryT('statusOk')
  if (refresh.mode === 'partial') {
    statusText = libraryT('statusPartial', { count: refresh.failedCount })
  } else if (refresh.mode === 'offline') {
    statusText = libraryT('statusOffline')
  } else if (refresh.mode === 'rate_limited' || refresh.mode === 'error') {
    statusText = libraryT('statusError')
  }

  return (
    <div>
      <SettingRow label={t('backgroundRefresh')} description={t('backgroundRefreshDescription')}>
        <Switch
          checked={autoRefresh}
          onCheckedChange={(checked) => update({ libraryAutoRefresh: checked })}
          aria-label={t('backgroundRefresh')}
        />
      </SettingRow>

      <SettingRow
        label={t('refreshInterval')}
        description={t('refreshIntervalDescription')}
        htmlFor="setting-interval"
      >
        <Select
          id="setting-interval"
          value={String(interval)}
          onChange={(event) => {
            const value = Number(event.target.value)
            if (value === 15 || value === 30 || value === 60 || value === 180) {
              update({ refreshIntervalMinutes: value })
            }
          }}
        >
          {[15, 30, 60, 180].map((value) => (
            <option key={value} value={value}>
              {intervalLabel[value]}
            </option>
          ))}
        </Select>
      </SettingRow>

      <SettingRow
        label={t('manualRefresh')}
        description={
          refresh.lastRunAt
            ? libraryT('lastUpdated', {
                date: formatDate(refresh.lastRunAt, locale) ?? ''
              })
            : libraryT('neverChecked')
        }
      >
        <div className="flex flex-wrap items-center gap-2 sm:justify-end">
          <Button
            variant="secondary"
            onClick={() => void runLibraryRefresh({ manual: true })}
            disabled={refresh.running}
          >
            {refresh.running ? libraryT('refreshing') : libraryT('manualRefresh')}
          </Button>
          <Link
            href="/library"
            className="inline-flex min-h-10 items-center rounded-sm px-2 text-sm font-medium underline-offset-4 hover:underline"
          >
            {t('openLibrary')}
          </Link>
        </div>
      </SettingRow>

      <p role="status" className="pt-3 text-sm text-muted-foreground">
        {statusText}
      </p>
    </div>
  )
}
