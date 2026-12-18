'use client'

import { useId } from 'react'
import { useTranslations } from 'next-intl'
import { Button } from '@/components/ui/button'
import { Switch } from '@/components/ui/switch'
import { Select } from '@/components/ui/select'
import { ChakraRangeSlider } from '@/components/ui/chakra-slider'
import { Label } from '@/components/ui/label'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle
} from '@/components/ui/dialog'
import { usePreferencesStore } from '@/state/preferences'
import { MAX_ZOOM, MIN_ZOOM, useReaderStore } from '@/state/reader'
import type { AutoScrollControls } from '@/lib/reader/use-auto-scroll'

export function ReaderControls({
  open,
  onOpenChange,
  auto,
  onOpenHelp
}: {
  open: boolean
  onOpenChange: (open: boolean) => void
  auto: AutoScrollControls
  onOpenHelp: () => void
}) {
  const t = useTranslations('reader')
  const common = useTranslations('common')
  const settingsT = useTranslations('settings')
  const baseId = useId()

  const layout = useReaderStore((state) => state.layout)
  const direction = useReaderStore((state) => state.direction)
  const fit = useReaderStore((state) => state.fit)
  const zoom = useReaderStore((state) => state.zoom)
  const setLayout = useReaderStore((state) => state.setLayout)
  const setDirection = useReaderStore((state) => state.setDirection)
  const setFit = useReaderStore((state) => state.setFit)
  const setZoom = useReaderStore((state) => state.setZoom)

  const speed = usePreferencesStore((state) => state.autoScrollSpeed)
  const update = usePreferencesStore((state) => state.update)
  const dataSaver = usePreferencesStore((state) => state.dataSaver)
  const pinchZoom = usePreferencesStore((state) => state.pinchZoom)

  const zoomPercent = Math.round(zoom * 100)

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent closeLabel={common('close')} className="max-w-lg">
        <DialogHeader>
          <DialogTitle>{t('layout')}</DialogTitle>
          <DialogDescription>{settingsT('readerDescription')}</DialogDescription>
        </DialogHeader>

        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor={`${baseId}-layout`}>{t('layout')}</Label>
              <Select
                id={`${baseId}-layout`}
                value={layout}
                onChange={(event) =>
                  setLayout(event.target.value === 'paged' ? 'paged' : 'vertical')
                }
                className="mt-1.5"
              >
                <option value="vertical">{t('vertical')}</option>
                <option value="paged">{t('paged')}</option>
              </Select>
            </div>
            <div>
              <Label htmlFor={`${baseId}-fit`}>{t('fit')}</Label>
              <Select
                id={`${baseId}-fit`}
                value={fit}
                disabled={layout !== 'paged'}
                onChange={(event) => setFit(event.target.value === 'height' ? 'height' : 'width')}
                className="mt-1.5"
              >
                <option value="width">{t('fitWidth')}</option>
                <option value="height">{t('fitHeight')}</option>
              </Select>
            </div>
            <div>
              <Label htmlFor={`${baseId}-direction`}>{t('direction')}</Label>
              <Select
                id={`${baseId}-direction`}
                value={direction}
                disabled={layout !== 'paged'}
                onChange={(event) => setDirection(event.target.value === 'rtl' ? 'rtl' : 'ltr')}
                className="mt-1.5"
              >
                <option value="ltr">{t('ltr')}</option>
                <option value="rtl">{t('rtl')}</option>
              </Select>
            </div>
            <div>
              <Label htmlFor={`${baseId}-speed`}>{t('speed')}</Label>
              <div className="mt-3">
                <ChakraRangeSlider
                  id={`${baseId}-speed`}
                  label={t('speed')}
                  value={speed}
                  min={20}
                  max={240}
                  step={10}
                  onChange={(value) => update({ autoScrollSpeed: value })}
                />
              </div>
              <div className="mt-1 flex justify-between text-xs text-muted-foreground">
                <span>{t('slow')}</span>
                <span>{t('fast')}</span>
              </div>
            </div>
          </div>

          {layout === 'vertical' ? (
            <div className="rounded-sm border border-border bg-background/40 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm font-medium">{t('autoScroll')}</p>
                <div className="flex flex-wrap gap-2">
                  {auto.state === 'idle' ? (
                    <Button size="sm" onClick={auto.start}>
                      {t('start')}
                    </Button>
                  ) : null}
                  {auto.state === 'running' ? (
                    <Button size="sm" variant="secondary" onClick={auto.pause}>
                      {t('pause')}
                    </Button>
                  ) : null}
                  {auto.state === 'paused' ? (
                    <Button size="sm" onClick={auto.resume}>
                      {t('resume')}
                    </Button>
                  ) : null}
                  {auto.state !== 'idle' ? (
                    <Button size="sm" variant="ghost" onClick={auto.stop}>
                      {t('stop')}
                    </Button>
                  ) : null}
                </div>
              </div>
              <p className="mt-1 text-xs text-muted-foreground">
                {t('speed')}: {speed}
              </p>
            </div>
          ) : null}

          <div className="flex items-start justify-between gap-4">
            <div>
              <p className="text-sm font-medium">{t('pinchZoom')}</p>
              <p className="mt-0.5 text-xs leading-relaxed text-muted-foreground">
                {t('zoomHint')}
              </p>
            </div>
            <Switch
              checked={pinchZoom}
              onCheckedChange={(checked) => update({ pinchZoom: checked })}
            />
          </div>

          {pinchZoom ? (
            <div className="flex flex-wrap items-center gap-2">
              <Button
                size="sm"
                variant="secondary"
                onClick={() => setZoom(zoom - 0.25)}
                disabled={zoom <= MIN_ZOOM}
              >
                {t('zoomOut')}
              </Button>
              <Button
                size="sm"
                variant="secondary"
                onClick={() => setZoom(zoom + 0.25)}
                disabled={zoom >= MAX_ZOOM}
              >
                {t('zoomIn')}
              </Button>
              <Button size="sm" variant="ghost" onClick={() => setZoom(1)}>
                {t('zoomReset')}
              </Button>
              <span className="tabular text-xs text-muted-foreground">{zoomPercent}%</span>
            </div>
          ) : null}

          <div className="flex items-start justify-between gap-4 border-t border-border pt-4">
            <div>
              <p className="text-sm font-medium">{common('dataSaver')}</p>
              <p className="mt-0.5 text-xs leading-relaxed text-muted-foreground">
                {t('dataSaver')}
              </p>
            </div>
            <Switch
              checked={dataSaver}
              onCheckedChange={(checked) => update({ dataSaver: checked })}
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-4">
            <Button variant="secondary" size="sm" onClick={onOpenHelp}>
              {t('shortcuts')}
            </Button>
            <Button variant="ghost" size="sm" onClick={() => onOpenChange(false)}>
              {common('close')}
            </Button>
          </div>
        </div>
      </DialogContent>
    </Dialog>
  )
}
