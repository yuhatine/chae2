'use client'

import { useTranslations } from 'next-intl'
import { usePreferencesStore, type ThemeSetting } from '@/state/preferences'

const sequence: ThemeSetting[] = ['light', 'dark', 'system']

export function ThemeToggle({ className }: { className?: string }) {
  const t = useTranslations('common')
  const theme = usePreferencesStore((state) => state.theme)
  const hydrated = usePreferencesStore((state) => state.hydrated)
  const update = usePreferencesStore((state) => state.update)
  const label =
    theme === 'light' ? t('themeLight') : theme === 'dark' ? t('themeDark') : t('themeSystem')

  const cycle = () => {
    const index = sequence.indexOf(theme)
    const next = sequence[(index + 1) % sequence.length] ?? 'system'
    update({ theme: next })
  }

  return (
    <button
      type="button"
      onClick={cycle}
      disabled={!hydrated}
      className={`control-border inline-flex min-h-9 items-center gap-2 rounded-sm border border-border px-2 text-sm text-muted-foreground hover:bg-surface-alt hover:text-foreground ${className ?? ''}`}
      aria-label={`${t('theme')}: ${label}`}
      title={`${t('theme')}: ${label}`}
    >
      <span
        aria-hidden="true"
        className="theme-swatch inline-block h-2.5 w-2.5 rounded-full border border-current"
      />
      <span>{label}</span>
    </button>
  )
}
