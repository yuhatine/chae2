'use client'

import { useState } from 'react'
import { useTranslations } from 'next-intl'
import { MenuIcon } from '@/components/ui/icons'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger
} from '@/components/ui/dialog'
import { usePreferencesStore } from '@/state/preferences'
import { LocaleSwitcher } from './locale-switcher'
import { ThemeToggle } from './theme-toggle'
import { NavLinks } from './nav-links'

export function MobileNav() {
  const common = useTranslations('common')
  const settings = useTranslations('settings')
  const [open, setOpen] = useState(false)
  const dataSaver = usePreferencesStore((state) => state.dataSaver)
  const reducedMotion = usePreferencesStore((state) => state.reducedMotion)
  const update = usePreferencesStore((state) => state.update)

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <button
          type="button"
          className="control-border inline-flex min-h-11 items-center gap-2 rounded-sm border border-border-strong px-2.5 text-sm font-medium text-foreground hover:bg-surface-alt md:hidden"
        >
          <MenuIcon />
          <span>{common('menu')}</span>
        </button>
      </DialogTrigger>
      <DialogContent closeLabel={common('close')} className="max-w-sm">
        <DialogHeader>
          <DialogTitle>{common('appName')}</DialogTitle>
          <DialogDescription>{common('tagline')}</DialogDescription>
        </DialogHeader>
        <div className="space-y-6">
          <NavLinks onNavigate={() => setOpen(false)} />
          <hr className="editorial-rule" />
          <div className="space-y-3">
            <LocaleSwitcher compact />
            <div className="flex items-center justify-between gap-3">
              <span className="text-sm text-muted-foreground">{common('theme')}</span>
              <ThemeToggle />
            </div>
            <label className="flex items-center justify-between gap-3 text-sm">
              <span>{common('dataSaver')}</span>
              <input
                type="checkbox"
                checked={dataSaver}
                onChange={(event) => update({ dataSaver: event.target.checked })}
                className="h-5 w-5 accent-[var(--accent)]"
              />
            </label>
            <label className="flex items-center justify-between gap-3 text-sm">
              <span>{settings('reducedMotion')}</span>
              <input
                type="checkbox"
                checked={reducedMotion === 'always'}
                onChange={(event) =>
                  update({ reducedMotion: event.target.checked ? 'always' : 'system' })
                }
                className="h-5 w-5 accent-[var(--accent)]"
              />
            </label>
          </div>
        </div>
      </DialogContent>
    </Dialog>
  )
}
