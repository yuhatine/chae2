'use client'

import { useState } from 'react'
import { useTranslations } from 'next-intl'
import { usePreferencesStore } from '@/state/preferences'
import { Switch } from '@/components/ui/switch'
import { Select } from '@/components/ui/select'
import { ChakraRangeSlider } from '@/components/ui/chakra-slider'
import { Button } from '@/components/ui/button'
import { ReaderShortcuts } from '@/components/reader/reader-shortcuts'
import { SettingRow } from './setting-row'

export function ReaderSection() {
  const t = useTranslations('settings')
  const readerT = useTranslations('reader')
  const [helpOpen, setHelpOpen] = useState(false)

  const layout = usePreferencesStore((state) => state.readerLayout)
  const direction = usePreferencesStore((state) => state.readerDirection)
  const pageFit = usePreferencesStore((state) => state.pageFit)
  const pinchZoom = usePreferencesStore((state) => state.pinchZoom)
  const speed = usePreferencesStore((state) => state.autoScrollSpeed)
  const update = usePreferencesStore((state) => state.update)

  return (
    <div>
      <SettingRow label={t('layout')} description={t('layoutDescription')} htmlFor="setting-layout">
        <Select
          id="setting-layout"
          value={layout}
          onChange={(event) => {
            const value = event.target.value
            if (value === 'vertical' || value === 'paged') update({ readerLayout: value })
          }}
        >
          <option value="vertical">{readerT('vertical')}</option>
          <option value="paged">{readerT('paged')}</option>
        </Select>
      </SettingRow>

      <SettingRow
        label={t('direction')}
        description={t('directionDescription')}
        htmlFor="setting-direction"
      >
        <Select
          id="setting-direction"
          value={direction}
          onChange={(event) => {
            const value = event.target.value
            if (value === 'ltr' || value === 'rtl') update({ readerDirection: value })
          }}
        >
          <option value="ltr">{readerT('ltr')}</option>
          <option value="rtl">{readerT('rtl')}</option>
        </Select>
      </SettingRow>

      <SettingRow label={t('pageFit')} description={t('pageFitDescription')} htmlFor="setting-fit">
        <Select
          id="setting-fit"
          value={pageFit}
          onChange={(event) => {
            const value = event.target.value
            if (value === 'width' || value === 'height') update({ pageFit: value })
          }}
        >
          <option value="width">{readerT('fitWidth')}</option>
          <option value="height">{readerT('fitHeight')}</option>
        </Select>
      </SettingRow>

      <SettingRow
        label={t('autoScrollSpeed')}
        description={t('autoScrollDescription')}
        htmlFor="setting-speed"
      >
        <ChakraRangeSlider
          id="setting-speed"
          label={t('autoScrollSpeed')}
          value={speed}
          min={20}
          max={240}
          step={10}
          onChange={(value) => update({ autoScrollSpeed: value })}
          className="sm:w-52"
        />
      </SettingRow>

      <SettingRow label={t('pinchZoom')} description={t('pinchZoomDescription')}>
        <Switch
          checked={pinchZoom}
          onCheckedChange={(checked) => update({ pinchZoom: checked })}
          aria-label={t('pinchZoom')}
        />
      </SettingRow>

      <SettingRow label={t('keyboardHelp')} description={t('keyboardHelpDescription')}>
        <Button variant="secondary" onClick={() => setHelpOpen(true)}>
          {t('keyboardHelp')}
        </Button>
        <ReaderShortcuts open={helpOpen} onOpenChange={setHelpOpen} />
      </SettingRow>
    </div>
  )
}
