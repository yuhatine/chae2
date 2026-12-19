'use client'

import { ChakraProvider, createSystem, defaultConfig, defineConfig, Slider } from '@chakra-ui/react'
import { cn } from '@/lib/utils'

// Chakra UI is used selectively for the range slider because Ark UI provides a
// fully accessible keyboard/pointer slider primitive. The system disables
// Chakra's preflight so it cannot overwrite the Tailwind/shadcn base styles.
const chakraSystem = createSystem(
  defaultConfig,
  defineConfig({
    preflight: false,
    globalCss: {}
  })
)

interface ChakraRangeSliderProps {
  id?: string
  label: string
  value: number
  min: number
  max: number
  step: number
  disabled?: boolean
  valueSuffix?: string
  onChange: (value: number) => void
  className?: string
}

export function ChakraRangeSlider({
  id,
  label,
  value,
  min,
  max,
  step,
  disabled,
  valueSuffix,
  onChange,
  className
}: ChakraRangeSliderProps) {
  return (
    <ChakraProvider value={chakraSystem}>
      <Slider.Root
        id={id}
        value={[value]}
        min={min}
        max={max}
        step={step}
        disabled={disabled}
        onValueChange={(details) => {
          const next = details.value[0]
          if (typeof next === 'number') onChange(next)
        }}
        className={cn('flex w-full flex-col gap-1', className)}
        unstyled
      >
        <Slider.Label className="sr-only">{label}</Slider.Label>
        <Slider.Control className="flex items-center gap-3">
          <Slider.Track className="relative h-1.5 flex-1 rounded-full bg-border">
            <Slider.Range className="absolute inset-y-0 left-0 rounded-full bg-accent" />
          </Slider.Track>
          <Slider.Thumb
            index={0}
            className="h-4 w-4 rounded-full border border-border-strong bg-surface shadow-sm"
          >
            <Slider.HiddenInput />
          </Slider.Thumb>
          <Slider.ValueText className="tabular min-w-8 text-right text-xs text-muted-foreground">
            {value}
            {valueSuffix ?? ''}
          </Slider.ValueText>
        </Slider.Control>
      </Slider.Root>
    </ChakraProvider>
  )
}
