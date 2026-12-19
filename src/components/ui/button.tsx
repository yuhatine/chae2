import type { ButtonHTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '@/lib/utils'

const buttonVariants = cva(
  'inline-flex items-center justify-center gap-2 rounded-sm font-medium transition-[background-color,border-color,color] duration-150 disabled:pointer-events-none',
  {
    variants: {
      variant: {
        primary: 'bg-accent text-accent-foreground hover:bg-accent-hover',
        secondary: 'border border-border-strong bg-surface text-foreground hover:bg-surface-alt',
        ghost: 'text-foreground hover:bg-surface-alt',
        subtle: 'bg-surface-alt text-foreground hover:bg-border',
        destructive: 'bg-destructive text-white hover:opacity-90'
      },
      size: {
        sm: 'min-h-8 px-3 text-sm',
        md: 'min-h-10 px-4 text-sm',
        lg: 'min-h-12 px-5 text-base'
      }
    },
    defaultVariants: {
      variant: 'primary',
      size: 'md'
    }
  }
)

export interface ButtonProps
  extends ButtonHTMLAttributes<HTMLButtonElement>, VariantProps<typeof buttonVariants> {}

export function Button({ className, variant, size, type, ...props }: ButtonProps) {
  const bordered = variant === 'secondary' || variant === 'destructive'
  return (
    <button
      type={type ?? 'button'}
      data-variant={variant ?? 'primary'}
      className={cn(buttonVariants({ variant, size }), bordered && 'control-border', className)}
      {...props}
    />
  )
}

export { buttonVariants }
