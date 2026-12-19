'use client'

import { useEffect } from 'react'
import { MotionConfig } from 'motion/react'
import { usePreferencesStore } from '@/state/preferences'

/**
 * Rehydrates persisted preferences once per app session and keeps the
 * document-level design tokens (theme, surface, contrast, motion, text scale)
 * in sync with the store.
 */
export function PreferencesProvider({ children }: { children: React.ReactNode }) {
  const theme = usePreferencesStore((state) => state.theme)
  const surface = usePreferencesStore((state) => state.surface)
  const contrast = usePreferencesStore((state) => state.contrast)
  const reducedMotion = usePreferencesStore((state) => state.reducedMotion)
  const textScale = usePreferencesStore((state) => state.textScale)

  useEffect(() => {
    let active = true
    void usePreferencesStore.persist.rehydrate().then(() => {
      if (active) {
        usePreferencesStore.getState().setHydrated(true)
      }
    })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    const root = document.documentElement

    const apply = () => {
      const dark =
        theme === 'dark' ||
        (theme === 'system' && window.matchMedia('(prefers-color-scheme: dark)').matches)
      root.setAttribute('data-theme', dark ? 'dark' : 'light')
      root.setAttribute('data-surface', surface)
      root.setAttribute('data-contrast', contrast)
      root.setAttribute('data-motion', reducedMotion === 'always' ? 'reduce' : 'system')
      root.style.setProperty('--text-scale', String(textScale / 100))
      const meta = document.querySelector('meta[name="theme-color"]')
      if (meta) {
        meta.setAttribute('content', dark ? '#161310' : '#f6f1e6')
      }
    }

    apply()
    const media = window.matchMedia('(prefers-color-scheme: dark)')
    const listener = () => {
      if (theme === 'system') apply()
    }
    media.addEventListener('change', listener)
    return () => media.removeEventListener('change', listener)
  }, [theme, surface, contrast, reducedMotion, textScale])

  return (
    <MotionConfig reducedMotion={reducedMotion === 'always' ? 'always' : 'user'}>
      {children}
    </MotionConfig>
  )
}
