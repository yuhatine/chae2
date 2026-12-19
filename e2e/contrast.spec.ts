import { expect, test } from '@playwright/test'

// WCAG 2.2 AA contrast check for the token pairs used by both visual styles.
function relativeLuminance(rgb: [number, number, number]): number {
  const channel = (value: number) => {
    const srgb = value / 255
    return srgb <= 0.03928 ? srgb / 12.92 : Math.pow((srgb + 0.055) / 1.055, 2.4)
  }
  return 0.2126 * channel(rgb[0]) + 0.7152 * channel(rgb[1]) + 0.0722 * channel(rgb[2])
}

function contrast(a: [number, number, number], b: [number, number, number]): number {
  const la = relativeLuminance(a)
  const lb = relativeLuminance(b)
  const [light, dark] = la > lb ? [la, lb] : [lb, la]
  return (light + 0.05) / (dark + 0.05)
}

function parseColor(value: string): { rgb: [number, number, number]; alpha: number } {
  const match = value.match(/rgba?\(([^)]+)\)/)
  if (!match || !match[1]) throw new Error(`unsupported color ${value}`)
  const parts = match[1].split(',').map((part) => parseFloat(part.trim()))
  return {
    rgb: [parts[0] ?? 0, parts[1] ?? 0, parts[2] ?? 0],
    alpha: parts.length > 3 ? (parts[3] ?? 1) : 1
  }
}

test.describe('contrast', () => {
  for (const style of ['monochrome', 'neobrutalism'] as const) {
    for (const theme of ['light', 'dark'] as const) {
      test(`${style} ${theme} theme text meets WCAG AA`, async ({ page }) => {
        await page.addInitScript((persistedStyle) => {
          localStorage.setItem(
            'chae-preferences',
            JSON.stringify({ state: { visualStyle: persistedStyle, theme: 'system' }, version: 2 })
          )
        }, style)
        await page.emulateMedia({ colorScheme: theme === 'dark' ? 'dark' : 'light' })
        await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
        await expect(page.locator('html')).toHaveAttribute('data-style', style)
        await expect(page.locator('html')).toHaveAttribute('data-theme', theme)
        await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

        const samples = await page.evaluate(() => {
          const styles = (selector: string) => {
            const element = document.querySelector(selector)
            if (!element) return null
            const computed = getComputedStyle(element)
            return { color: computed.color, background: computed.backgroundColor }
          }
          return {
            body: styles('body'),
            muted: styles('main p.text-muted-foreground') ?? styles('.text-muted-foreground'),
            accent: styles('a.text-accent') ?? styles('.text-accent'),
            control: styles('button[data-variant="primary"]')
          }
        })

        const bodyBackground = parseColor(samples.body?.background ?? 'rgb(0,0,0)').rgb
        const effectiveBackground = (value: string | undefined): [number, number, number] => {
          if (!value) return bodyBackground
          const parsed = parseColor(value)
          return parsed.alpha < 0.1 ? bodyBackground : parsed.rgb
        }

        const bodyLuminance = contrast(
          parseColor(samples.body?.color ?? 'rgb(0,0,0)').rgb,
          bodyBackground
        )
        expect(bodyLuminance).toBeGreaterThanOrEqual(4.5)

        if (samples.muted) {
          const muted = contrast(
            parseColor(samples.muted.color).rgb,
            effectiveBackground(samples.muted.background)
          )
          expect(muted, 'muted text contrast').toBeGreaterThanOrEqual(4.5)
        }
        if (samples.accent) {
          const accent = contrast(parseColor(samples.accent.color).rgb, bodyBackground)
          expect(accent, 'accent text contrast').toBeGreaterThanOrEqual(4.5)
        }
        if (samples.control) {
          const control = contrast(
            parseColor(samples.control.color).rgb,
            effectiveBackground(samples.control.background)
          )
          expect(control, 'control text contrast').toBeGreaterThanOrEqual(4.5)
        }
      })
    }
  }
})
