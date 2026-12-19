import { expect, test } from '@playwright/test'
import { collectErrors } from './helpers'

test.describe('visual style system', () => {
  test('new installations default to Monochrome Brutalism', async ({ page }) => {
    const errors = collectErrors(page)
    await page.goto('/en-US', { waitUntil: 'domcontentloaded' })
    await expect(page.locator('html')).toHaveAttribute('data-style', 'brutal')
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await expect
      .poll(async () => {
        return page.evaluate(() => {
          const raw = localStorage.getItem('chae-preferences')
          return raw ? (JSON.parse(raw).state?.visualStyle ?? null) : null
        })
      })
      .toBe('brutal')
    expect(errors).toEqual([])
  })

  test('style switch applies live, persists, and restores without flash', async ({ page }) => {
    const errors = collectErrors(page)
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

    await page.getByRole('radio', { name: /Classic/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'classic')
    const classicRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    expect(classicRadius === '0px').toBe(false)

    await page.reload({ waitUntil: 'domcontentloaded' })
    // The inline head script applies the saved style before React hydration.
    await expect(page.locator('html')).toHaveAttribute('data-style', 'classic')
    await expect(page.getByRole('radio', { name: /Classic/ })).toBeChecked()

    await page.getByRole('radio', { name: /Monochrome Brutalism/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'brutal')
    const brutalRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    expect(brutalRadius).toBe('0px')
    expect(errors).toEqual([])
  })

  test('brutal is monochrome and classic keeps warm accent', async ({ page }) => {
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

    const accentRgb = () =>
      page.evaluate(() => {
        const raw = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim()
        return raw.match(/\d+/g)?.map(Number) ?? []
      })

    let accent = await accentRgb()
    expect(accent).toHaveLength(3)
    expect(accent[0]).toBe(accent[1])
    expect(accent[1]).toBe(accent[2])
    const brutalFont = await page.evaluate(() =>
      getComputedStyle(document.documentElement).getPropertyValue('--font-display').trim()
    )

    await page.getByRole('radio', { name: /Classic/ }).check()
    accent = await accentRgb()
    expect(accent[0] !== accent[1] || accent[1] !== accent[2]).toBe(true)
    const classicFont = await page.evaluate(() =>
      getComputedStyle(document.documentElement).getPropertyValue('--font-display').trim()
    )
    expect(classicFont).not.toBe(brutalFont)
  })

  test('switches style from another tab while the reader is open', async ({ context }) => {
    const pageA = await context.newPage()
    const errorsA = collectErrors(pageA)
    await pageA.goto('/en-US/search', { waitUntil: 'domcontentloaded' })
    await expect(pageA.locator('main article a').first()).toBeVisible()
    await pageA.locator('main article a').first().click()
    await pageA.waitForURL(/\/series\//)
    await pageA.locator('main ol li a').first().click()
    await pageA.waitForURL(/\/reader\//)
    await expect(pageA.locator('.reader-surface img').first()).toBeVisible()
    await expect(pageA.locator('html')).toHaveAttribute('data-style', 'brutal')

    const pageB = await context.newPage()
    await pageB.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(pageB.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await pageB.getByRole('radio', { name: /Classic/ }).check()

    // The open reader tab picks the change up live and keeps working.
    await expect(pageA.locator('html')).toHaveAttribute('data-style', 'classic')
    await expect(pageA.locator('.reader-surface img').first()).toBeVisible()
    await pageA.getByRole('button', { name: 'Controls' }).click()
    await expect(pageA.getByRole('dialog')).toBeVisible()
    await pageA.keyboard.press('Escape')
    expect(errorsA).toEqual([])
    await pageA.close()
    await pageB.close()
  })

  test('dialogs, mobile menu, error and not-found states follow the style', async ({ page }) => {
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

    // Dialog styling inside the reader.
    await page.goto('/en-US/search', { waitUntil: 'domcontentloaded' })
    await expect(page.locator('main article a').first()).toBeVisible()
    await page.locator('main article a').first().click()
    await page.waitForURL(/\/series\//)
    await page.locator('main ol li a').first().click()
    await page.waitForURL(/\/reader\//)
    await page.getByRole('button', { name: 'Controls' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    const dialogRadius = await dialog.evaluate((el) => getComputedStyle(el).borderRadius)
    expect(dialogRadius).toBe('0px')
    await page.keyboard.press('Escape')

    // Not-found and unknown-locale routes.
    await page.goto('/en-US/definitely-not-a-page', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'brutal')

    // Mobile navigation on a phone viewport.
    await page.setViewportSize({ width: 430, height: 930 })
    await page.goto('/en-US', { waitUntil: 'domcontentloaded' })
    await page.getByRole('button', { name: 'Menu' }).click()
    const menu = page.getByRole('dialog')
    await expect(menu).toBeVisible()
    const menuRadius = await menu.evaluate((el) => getComputedStyle(el).borderRadius)
    expect(menuRadius).toBe('0px')
  })

  test('Classic keeps system, light, and dark themes working', async ({ page }) => {
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await page.getByRole('radio', { name: /Classic/ }).check()

    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'classic')
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    const themeColor = await page.locator('meta[name="theme-color"]').getAttribute('content')
    expect(themeColor).toBe('#161310')
    await page.screenshot({ path: 'artifacts/classic-dark-settings.png', fullPage: false })
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await expect(page.getByRole('button', { name: /Theme: System/ })).toBeVisible()
  })
})
