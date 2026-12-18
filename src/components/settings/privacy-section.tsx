'use client'

import { useEffect, useState } from 'react'
import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { useLibraryStore } from '@/state/library'
import { clearProgress } from '@/db/progress'
import { LAST_REFRESH_KEY } from '@/lib/library/refresh'
import { formatNumber } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle
} from '@/components/ui/dialog'
import { SettingRow } from './setting-row'

async function estimateUsage(): Promise<number | null> {
  try {
    if (!navigator.storage?.estimate) return null
    const estimate = await navigator.storage.estimate()
    return typeof estimate.usage === 'number' ? estimate.usage : null
  } catch {
    return null
  }
}

export function PrivacySection({ locale }: { locale: string }) {
  const t = useTranslations('settings')
  const common = useTranslations('common')
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [usage, setUsage] = useState<number | null>(null)
  const [supported, setSupported] = useState(true)
  const [cleared, setCleared] = useState(false)

  useEffect(() => {
    let active = true
    void estimateUsage().then((value) => {
      if (!active) return
      setUsage(value)
      setSupported(value !== null)
    })
    return () => {
      active = false
    }
  }, [])

  const clearData = async () => {
    await useLibraryStore.getState().reset()
    await clearProgress()
    usePreferencesStore.getState().resetPreferences()
    try {
      window.localStorage.removeItem(LAST_REFRESH_KEY)
    } catch {
      // Local storage may be unavailable; local data is already reset.
    }
    setUsage(await estimateUsage())
    setConfirmOpen(false)
    setCleared(true)
  }

  return (
    <div>
      <SettingRow label={t('storageUsage')} description={t('storageUsageDescription')}>
        <p className="tabular text-sm text-muted-foreground">
          {supported
            ? usage !== null
              ? `${formatNumber(Math.round((usage / (1024 * 1024)) * 10) / 10, locale)} MB`
              : t('storageUnavailable')
            : t('storageUnavailable')}
        </p>
      </SettingRow>

      <SettingRow label={t('privacy')} description={t('privacyDescription')}>
        <p className="text-sm text-muted-foreground">{common('localOnly')}</p>
      </SettingRow>

      <SettingRow label={t('clearData')} description={t('clearDataDescription')}>
        <Button variant="destructive" onClick={() => setConfirmOpen(true)}>
          {t('clearData')}
        </Button>
      </SettingRow>

      {cleared ? (
        <p role="status" className="pt-3 text-sm text-muted-foreground">
          {t('dataCleared')}
        </p>
      ) : null}

      <Dialog open={confirmOpen} onOpenChange={setConfirmOpen}>
        <DialogContent closeLabel={common('close')} className="max-w-md">
          <DialogHeader>
            <DialogTitle>{t('clearConfirmTitle')}</DialogTitle>
            <DialogDescription>{t('clearConfirmBody')}</DialogDescription>
          </DialogHeader>
          <div className="flex flex-wrap justify-end gap-2">
            <Button variant="ghost" onClick={() => setConfirmOpen(false)}>
              {common('cancel')}
            </Button>
            <Button variant="destructive" onClick={() => void clearData()}>
              {t('confirmClear')}
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  )
}
