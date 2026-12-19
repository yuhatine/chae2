import { expect, test, type Page } from '@playwright/test'
import { collectErrors, expectNoHorizontalOverflow, mockImages } from './helpers'

const VIEWPORTS = [
  { name: 'small-phone', width: 360, height: 800 },
  { name: 'large-phone', width: 430, height: 930 },
  { name: 'tablet', width: 768, height: 1024 },
  { name: 'laptop', width: 1366, height: 768 },
  { name: 'wide', width: 1600, height: 1000 }
]

async function firstSeriesPath(page: Page): Promise<string> {
  await page.goto('/en-US/search')
  await page.locator('main article a').first().click()
  await page.waitForURL(/\/en-US\/series\//)
  return new URL(page.url()).pathname
}

test.describe('responsive layouts', () => {
  for (const style of ['monochrome', 'neobrutalism'] as const) {
    for (const viewport of VIEWPORTS) {
      test(`${style} ${viewport.name} has no horizontal overflow across key routes`, async ({
        page
      }) => {
        const errors = collectErrors(page)
        await mockImages(page)
        await page.addInitScript((persistedStyle) => {
          localStorage.setItem(
            'chae-preferences',
            JSON.stringify({ state: { visualStyle: persistedStyle, theme: 'system' }, version: 2 })
          )
        }, style)
        await page.setViewportSize({ width: viewport.width, height: viewport.height })

        await page.goto('/en-US')
        await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
        await expect(page.locator('html')).toHaveAttribute('data-style', style)
        await expectNoHorizontalOverflow(page)
        await page.screenshot({
          path: `artifacts/after-${style}/home-${viewport.name}.png`,
          fullPage: true
        })

        await page.goto('/en-US/search')
        await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
        await expectNoHorizontalOverflow(page)
        await page.screenshot({
          path: `artifacts/after-${style}/search-${viewport.name}.png`,
          fullPage: true
        })

        const seriesPath = await firstSeriesPath(page)
        await expectNoHorizontalOverflow(page)
        await page.screenshot({
          path: `artifacts/after-${style}/series-${viewport.name}.png`,
          fullPage: true
        })

        await page.goto(seriesPath)
        await page.locator('main ol li a').first().click()
        await page.waitForURL(/\/en-US\/reader\//)
        await expect(page.locator('.reader-surface img').first()).toBeVisible()
        await expectNoHorizontalOverflow(page)
        await page.screenshot({
          path: `artifacts/after-${style}/reader-${viewport.name}.png`,
          fullPage: false
        })

        await page.goto('/en-US/library')
        await expectNoHorizontalOverflow(page)

        await page.goto('/en-US/settings')
        await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
        await expectNoHorizontalOverflow(page)
        await page.screenshot({
          path: `artifacts/after-${style}/settings-${viewport.name}.png`,
          fullPage: true
        })

        expect(errors).toEqual([])
      })
    }
  }

  test('Japanese and Spanish locales render without overflow in both styles', async ({ page }) => {
    await mockImages(page)
    for (const style of ['monochrome', 'neobrutalism'] as const) {
      await page.addInitScript((persistedStyle) => {
        localStorage.setItem(
          'chae-preferences',
          JSON.stringify({ state: { visualStyle: persistedStyle, theme: 'system' }, version: 2 })
        )
      }, style)
      for (const [locale, heading] of [
        ['ja-JP', '発見'],
        ['es-ES', 'Descubrir'],
        ['id-ID', 'Jelajahi']
      ] as const) {
        await page.setViewportSize({ width: 430, height: 930 })
        await page.goto(`/${locale}`, { waitUntil: 'domcontentloaded' })
        await expect(page.getByRole('heading', { level: 1, name: heading })).toBeVisible()
        await expect(page.locator('html')).toHaveAttribute('lang', locale)
        await expectNoHorizontalOverflow(page)
      }
    }
  })

  test('mobile navigation opens, is dismissible, and moves focus', async ({ page }) => {
    await mockImages(page)
    await page.setViewportSize({ width: 430, height: 930 })
    await page.goto('/en-US')
    await page.getByRole('button', { name: 'Menu' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    await expect(dialog.getByRole('link', { name: 'Search' })).toBeVisible()
    await page.keyboard.press('Escape')
    await expect(dialog).toBeHidden()
    await expect(page.getByRole('button', { name: 'Menu' })).toBeFocused()
  })

  test('theme switching works in both directions and persists', async ({ page }) => {
    await page.goto('/en-US')
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    await page.reload()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    await page.screenshot({ path: 'artifacts/home-dark.png', fullPage: true })
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
  })

  test('keyboard focus is visible and skip link works', async ({ page }) => {
    await page.goto('/en-US')
    await page.keyboard.press('Tab')
    const skip = page.getByRole('link', { name: 'Skip to content' })
    await expect(skip).toBeFocused()
    const outline = await skip.evaluate((element) => getComputedStyle(element).outlineWidth)
    expect(outline).not.toBe('0px')
    await page.keyboard.press('Enter')
    await expect(page.locator('#main')).toBeVisible()
  })

  test('reduced motion preference disables transitions', async ({ page }) => {
    await page.emulateMedia({ reducedMotion: 'reduce' })
    await page.goto('/en-US/settings')
    await page.getByLabel('Reduced motion').selectOption('always')
    await page.reload()
    await expect(page.locator('html')).toHaveAttribute('data-motion', 'reduce')
  })
})
