'use client'

import { useEffect } from 'react'
import { MotionConfig } from 'motion/react'
import { PREFERENCES_STORAGE_KEY, usePreferencesStore } from '@/state/preferences'

/**
 * Rehydrates persisted preferences once per app session and keeps the
 * document-level design tokens (theme, surface, contrast, motion, text scale)
 * in sync with the store.
 */
export function PreferencesProvider({ children }: { children: React.ReactNode }) {
  const visualStyle = usePreferencesStore((state) => state.visualStyle)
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

  // Keep style and appearance preferences live across open tabs.
  useEffect(() => {
    const onStorage = (event: StorageEvent) => {
      if (event.key === PREFERENCES_STORAGE_KEY) {
        void usePreferencesStore.persist.rehydrate()
      }
    }
    window.addEventListener('storage', onStorage)
    return () => window.removeEventListener('storage', onStorage)
  }, [])

  useEffect(() => {
    const root = document.documentElement

    const apply = () => {
      const dark =
        theme === 'dark' ||
        (theme === 'system' && window.matchMedia('(prefers-color-scheme: dark)').matches)
      root.setAttribute('data-style', visualStyle)
      root.setAttribute('data-theme', dark ? 'dark' : 'light')
      root.setAttribute('data-surface', surface)
      root.setAttribute('data-contrast', contrast)
      root.setAttribute('data-motion', reducedMotion === 'always' ? 'reduce' : 'system')
      root.style.setProperty('--text-scale', String(textScale / 100))
      const meta = document.querySelector('meta[name="theme-color"]')
      if (meta) {
        const neobrutal = visualStyle === 'neobrutalism'
        meta.setAttribute(
          'content',
          neobrutal ? (dark ? '#0d0d0d' : '#f4f4f0') : dark ? '#111110' : '#ffffff'
        )
      }
    }

    apply()
    const media = window.matchMedia('(prefers-color-scheme: dark)')
    const listener = () => {
      if (theme === 'system') apply()
    }
    media.addEventListener('change', listener)
    return () => media.removeEventListener('change', listener)
  }, [visualStyle, theme, surface, contrast, reducedMotion, textScale])

  return (
    <MotionConfig reducedMotion={reducedMotion === 'always' ? 'always' : 'user'}>
      {children}
    </MotionConfig>
  )
}
