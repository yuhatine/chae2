'use client'

import { useEffect, useState } from 'react'
import { useTranslations } from 'next-intl'
import type { Series } from '@/lib/api/contracts'
import { useLibraryStore } from '@/state/library'
import { Button } from '@/components/ui/button'

export function SaveToLibrary({
  series,
  markSeen = false
}: {
  series: Series
  markSeen?: boolean
}) {
  const t = useTranslations('series')
  const [saving, setSaving] = useState(false)
  const records = useLibraryStore((state) => state.records)
  const hydrated = useLibraryStore((state) => state.hydrated)
  const [notice, setNotice] = useState<string | null>(null)
  const record = records[series.id]
  const saved = Boolean(record)

  useEffect(() => {
    const store = useLibraryStore.getState()
    void store.hydrate()
  }, [])

  useEffect(() => {
    if (markSeen && saved) {
      void useLibraryStore.getState().markSeen(series.id)
    }
    // Marking is intentionally idempotent and happens only when the store
    // finishes hydrating.
  }, [markSeen, saved, series.id])

  const toggle = async () => {
    setSaving(true)
    const store = useLibraryStore.getState()
    if (saved) {
      await store.remove(series.id)
      setNotice(t('removed'))
    } else {
      const ok = await store.save(series)
      setNotice(ok ? t('added') : t('saveHint'))
    }
    setSaving(false)
  }

  if (!hydrated) {
    return (
      <span className="inline-flex min-h-12 items-center rounded-sm border border-border bg-surface px-4 text-sm font-medium text-muted-foreground">
        {t('save')}
      </span>
    )
  }

  return (
    <div className="flex flex-wrap items-center gap-3">
      <Button
        variant={saved ? 'secondary' : 'primary'}
        onClick={() => void toggle()}
        disabled={saving}
        aria-pressed={saved}
      >
        {saved ? t('saved') : t('save')}
      </Button>
      <span className="text-xs text-muted-foreground">{t('saveHint')}</span>
      <span role="status" className="sr-only">
        {notice ?? ''}
      </span>
    </div>
  )
}
