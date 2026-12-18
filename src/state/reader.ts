import { create } from 'zustand'
import type { ReaderDirection, ReaderLayout, PageFit } from '@/state/preferences'

export type AutoScrollState = 'idle' | 'running' | 'paused'

interface ReaderSession {
  layout: ReaderLayout
  direction: ReaderDirection
  fit: PageFit
  zoom: number
  toolbarVisible: boolean
  autoScroll: AutoScrollState
  currentPage: number
  setLayout: (layout: ReaderLayout) => void
  setDirection: (direction: ReaderDirection) => void
  setFit: (fit: PageFit) => void
  setZoom: (zoom: number) => void
  toggleToolbar: () => void
  setAutoScroll: (state: AutoScrollState) => void
  setCurrentPage: (page: number) => void
}

export const MIN_ZOOM = 1
export const MAX_ZOOM = 3
export const ZOOM_STEP = 0.25

export const useReaderStore = create<ReaderSession>((set) => ({
  layout: 'vertical',
  direction: 'ltr',
  fit: 'width',
  zoom: MIN_ZOOM,
  toolbarVisible: true,
  autoScroll: 'idle',
  currentPage: 1,
  setLayout: (layout) => set({ layout, zoom: MIN_ZOOM }),
  setDirection: (direction) => set({ direction }),
  setFit: (fit) => set({ fit }),
  setZoom: (zoom) => set({ zoom: Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoom)) }),
  toggleToolbar: () => set((state) => ({ toolbarVisible: !state.toolbarVisible })),
  setAutoScroll: (autoScroll) => set({ autoScroll }),
  setCurrentPage: (currentPage) => set({ currentPage })
}))
