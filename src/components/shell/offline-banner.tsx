'use client'

import { useSyncExternalStore } from 'react'
import { useTranslations } from 'next-intl'

function subscribe(callback: () => void): () => void {
  window.addEventListener('online', callback)
  window.addEventListener('offline', callback)
  return () => {
    window.removeEventListener('online', callback)
    window.removeEventListener('offline', callback)
  }
}

function getSnapshot(): boolean {
  return navigator.onLine
}

function getServerSnapshot(): boolean {
  return true
}

export function OfflineBanner() {
  const t = useTranslations('common')
  const online = useSyncExternalStore(subscribe, getSnapshot, getServerSnapshot)

  if (online) return null

  return (
    <div
      role="status"
      className="offline-bar container-content flex items-center justify-between gap-3 border-b border-border bg-surface-alt px-4 py-2 text-sm text-foreground"
    >
      <span>{t('offline')}</span>
      <span className="text-muted-foreground">{t('localOnly')}</span>
    </div>
  )
}
