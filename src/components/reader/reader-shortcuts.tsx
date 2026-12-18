'use client'

import { useTranslations } from 'next-intl'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle
} from '@/components/ui/dialog'

const shortcuts = [
  { keys: ['PageDown', 'Space'], key: 'keyNextPage' },
  { keys: ['PageUp'], key: 'keyPreviousPage' },
  { keys: ['←', '→'], key: 'keyScroll' },
  { keys: ['Home', 'End'], key: 'keyScroll' },
  { keys: ['+', '-', '0'], key: 'keyZoomIn' },
  { keys: ['Escape'], key: 'keyClose' }
] as const

export function ReaderShortcuts({
  open,
  onOpenChange
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
}) {
  const t = useTranslations('reader')
  const common = useTranslations('common')

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent closeLabel={common('close')} className="max-w-md">
        <DialogHeader>
          <DialogTitle>{t('shortcutsTitle')}</DialogTitle>
          <DialogDescription>{t('help')}</DialogDescription>
        </DialogHeader>
        <dl className="space-y-3">
          <div className="flex items-start justify-between gap-4 border-b border-border pb-3">
            <dt className="text-sm">{t('keyToggleToolbar')}</dt>
            <dd className="flex gap-1">
              <kbd className="rounded-xs border border-border bg-surface-alt px-1.5 py-0.5 text-xs">
                Controls
              </kbd>
            </dd>
          </div>
          {shortcuts.map((item) => (
            <div
              key={item.key + item.keys.join('')}
              className="flex items-start justify-between gap-4 border-b border-border pb-3 last:border-b-0 last:pb-0"
            >
              <dt className="text-sm">{t(item.key)}</dt>
              <dd className="flex flex-wrap justify-end gap-1">
                {item.keys.map((key) => (
                  <kbd
                    key={key}
                    className="tabular rounded-xs border border-border bg-surface-alt px-1.5 py-0.5 text-xs"
                  >
                    {key}
                  </kbd>
                ))}
              </dd>
            </div>
          ))}
        </dl>
      </DialogContent>
    </Dialog>
  )
}
