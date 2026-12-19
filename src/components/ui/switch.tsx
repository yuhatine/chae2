'use client'

import * as SwitchPrimitive from '@radix-ui/react-switch'
import { cn } from '@/lib/utils'

interface SwitchProps {
  id?: string
  checked: boolean
  onCheckedChange: (checked: boolean) => void
  disabled?: boolean
  'aria-label'?: string
  'aria-describedby'?: string
}

export function Switch({
  id,
  checked,
  onCheckedChange,
  disabled,
  'aria-label': ariaLabel,
  'aria-describedby': ariaDescribedBy
}: SwitchProps) {
  return (
    <SwitchPrimitive.Root
      id={id}
      checked={checked}
      onCheckedChange={onCheckedChange}
      disabled={disabled}
      aria-label={ariaLabel}
      aria-describedby={ariaDescribedBy}
      className={cn(
        'relative h-6 w-11 shrink-0 rounded-[var(--radius-pill)] border transition-colors duration-150',
        checked ? 'border-accent bg-accent' : 'border-border-strong bg-surface-alt'
      )}
    >
      <SwitchPrimitive.Thumb
        className={cn(
          'block h-4 w-4 rounded-[var(--radius-pill)] bg-surface transition-transform duration-150',
          checked ? 'translate-x-6 bg-accent-foreground' : 'translate-x-1'
        )}
      />
    </SwitchPrimitive.Root>
  )
}
