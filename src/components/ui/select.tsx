import type { SelectHTMLAttributes } from 'react'
import { cn } from '@/lib/utils'

export function Select({ className, children, ...props }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <select
      className={cn(
        'control-border min-h-10 w-full rounded-sm border border-border-strong bg-surface px-2.5 text-sm text-foreground',
        className
      )}
      {...props}
    >
      {children}
    </select>
  )
}
