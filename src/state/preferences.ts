import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type ThemeSetting = 'system' | 'light' | 'dark'
export type SurfaceSetting = 'paper' | 'ink'
export type ReaderLayout = 'vertical' | 'paged'
export type ReaderDirection = 'ltr' | 'rtl'
export type PageFit = 'width' | 'height'
export type MotionSetting = 'system' | 'always'
export type ContrastSetting = 'normal' | 'strong'
export type TextScale = 100 | 112.5 | 125
export type VisualStyle = 'monochrome' | 'neobrutalism'
export type PrefetchCount = 0 | 1 | 2 | 3
export type RefreshInterval = 15 | 30 | 60 | 180

export interface PreferencesValues {
  visualStyle: VisualStyle
  theme: ThemeSetting
  surface: SurfaceSetting
  textScale: TextScale
  contrast: ContrastSetting
  reducedMotion: MotionSetting
  readerLayout: ReaderLayout
  readerDirection: ReaderDirection
  pageFit: PageFit
  autoScrollSpeed: number
  pinchZoom: boolean
  dataSaver: boolean
  prefetch: PrefetchCount
  libraryAutoRefresh: boolean
  refreshIntervalMinutes: RefreshInterval
}

export const PREFERENCES_STORAGE_KEY = 'chae-preferences'
export const PREFERENCES_VERSION = 3

export const DEFAULT_PREFERENCES: PreferencesValues = {
  visualStyle: 'monochrome',
  theme: 'system',
  surface: 'paper',
  textScale: 100,
  contrast: 'normal',
  reducedMotion: 'system',
  readerLayout: 'vertical',
  readerDirection: 'ltr',
  pageFit: 'width',
  autoScrollSpeed: 70,
  pinchZoom: false,
  dataSaver: false,
  prefetch: 1,
  libraryAutoRefresh: true,
  refreshIntervalMinutes: 60
}

function oneOf<T extends string | number>(value: unknown, allowed: readonly T[], fallback: T): T {
  return allowed.includes(value as T) ? (value as T) : fallback
}

function clampNumber(value: unknown, min: number, max: number, fallback: number): number {
  if (typeof value !== 'number' || !Number.isFinite(value)) return fallback
  return Math.min(max, Math.max(min, Math.round(value)))
}

/**
 * Normalizes persisted or imported preference data. Migrations from older
 * schemas funnel through this function so missing or invalid fields always
 * fall back to safe defaults.
 */
export function normalizePreferences(raw: unknown): PreferencesValues {
  const source =
    raw && typeof raw === 'object' && !Array.isArray(raw) ? (raw as Record<string, unknown>) : {}
  // Stage 2 shipped "brutal" and "classic"; map them onto the final two styles.
  const legacyStyle =
    source.visualStyle === 'brutal'
      ? 'neobrutalism'
      : source.visualStyle === 'classic'
        ? 'monochrome'
        : source.visualStyle
  return {
    visualStyle: oneOf(
      legacyStyle,
      ['monochrome', 'neobrutalism'] as const,
      DEFAULT_PREFERENCES.visualStyle
    ),
    theme: oneOf(source.theme, ['system', 'light', 'dark'] as const, DEFAULT_PREFERENCES.theme),
    surface: oneOf(source.surface, ['paper', 'ink'] as const, DEFAULT_PREFERENCES.surface),
    textScale: oneOf(source.textScale, [100, 112.5, 125] as const, DEFAULT_PREFERENCES.textScale),
    contrast: oneOf(source.contrast, ['normal', 'strong'] as const, DEFAULT_PREFERENCES.contrast),
    reducedMotion: oneOf(
      source.reducedMotion,
      ['system', 'always'] as const,
      DEFAULT_PREFERENCES.reducedMotion
    ),
    readerLayout: oneOf(
      source.readerLayout,
      ['vertical', 'paged'] as const,
      DEFAULT_PREFERENCES.readerLayout
    ),
    readerDirection: oneOf(
      source.readerDirection,
      ['ltr', 'rtl'] as const,
      DEFAULT_PREFERENCES.readerDirection
    ),
    pageFit: oneOf(source.pageFit, ['width', 'height'] as const, DEFAULT_PREFERENCES.pageFit),
    autoScrollSpeed: clampNumber(
      source.autoScrollSpeed,
      20,
      240,
      DEFAULT_PREFERENCES.autoScrollSpeed
    ),
    pinchZoom:
      typeof source.pinchZoom === 'boolean' ? source.pinchZoom : DEFAULT_PREFERENCES.pinchZoom,
    dataSaver:
      typeof source.dataSaver === 'boolean' ? source.dataSaver : DEFAULT_PREFERENCES.dataSaver,
    prefetch: oneOf(source.prefetch, [0, 1, 2, 3] as const, DEFAULT_PREFERENCES.prefetch),
    libraryAutoRefresh:
      typeof source.libraryAutoRefresh === 'boolean'
        ? source.libraryAutoRefresh
        : DEFAULT_PREFERENCES.libraryAutoRefresh,
    refreshIntervalMinutes: oneOf(
      source.refreshIntervalMinutes,
      [15, 30, 60, 180] as const,
      DEFAULT_PREFERENCES.refreshIntervalMinutes
    )
  }
}

interface PreferencesActions {
  hydrated: boolean
  setHydrated: (value: boolean) => void
  update: (patch: Partial<PreferencesValues>) => void
  resetPreferences: () => void
}

export type PreferencesStore = PreferencesValues & PreferencesActions

export const usePreferencesStore = create<PreferencesStore>()(
  persist(
    (set) => ({
      ...DEFAULT_PREFERENCES,
      hydrated: false,
      setHydrated: (value) => set({ hydrated: value }),
      update: (patch) =>
        set((state) => ({ ...state, ...normalizePreferences({ ...state, ...patch }) })),
      resetPreferences: () => set({ ...DEFAULT_PREFERENCES })
    }),
    {
      name: PREFERENCES_STORAGE_KEY,
      version: PREFERENCES_VERSION,
      skipHydration: true,
      partialize: (state) => ({
        visualStyle: state.visualStyle,
        theme: state.theme,
        surface: state.surface,
        textScale: state.textScale,
        contrast: state.contrast,
        reducedMotion: state.reducedMotion,
        readerLayout: state.readerLayout,
        readerDirection: state.readerDirection,
        pageFit: state.pageFit,
        autoScrollSpeed: state.autoScrollSpeed,
        pinchZoom: state.pinchZoom,
        dataSaver: state.dataSaver,
        prefetch: state.prefetch,
        libraryAutoRefresh: state.libraryAutoRefresh,
        refreshIntervalMinutes: state.refreshIntervalMinutes
      }),
      migrate: (persisted) => normalizePreferences(persisted),
      merge: (persisted, current) => ({
        ...current,
        ...normalizePreferences(persisted)
      })
    }
  )
)

export function effectivePrefetch(dataSaver: boolean, prefetch: PrefetchCount): number {
  return dataSaver ? 0 : prefetch
}
