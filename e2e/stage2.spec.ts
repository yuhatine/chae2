import { expect, test } from '@playwright/test'
import { collectErrors } from './helpers'

test.describe('visual style system', () => {
  test('new installations default to Monochrome', async ({ page }) => {
    const errors = collectErrors(page)
    await page.goto('/en-US', { waitUntil: 'domcontentloaded' })
    await expect(page.locator('html')).toHaveAttribute('data-style', 'monochrome')
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await expect
      .poll(async () => {
        return page.evaluate(() => {
          const raw = localStorage.getItem('chae-preferences')
          return raw ? (JSON.parse(raw).state?.visualStyle ?? null) : null
        })
      })
      .toBe('monochrome')
    expect(errors).toEqual([])
  })

  test('style switch applies live, persists, and restores without flash', async ({ page }) => {
    const errors = collectErrors(page)
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

    await page.getByRole('radio', { name: /Neobrutalism/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')
    const neobrutalRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    expect(neobrutalRadius).toBe('0px')

    await page.reload({ waitUntil: 'domcontentloaded' })
    // The inline head script applies the saved style before React hydration.
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')
    await expect(page.getByRole('radio', { name: /Neobrutalism/ })).toBeChecked()

    await page.getByRole('radio', { name: /Monochrome/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'monochrome')
    const monochromeRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    expect(monochromeRadius === '0px').toBe(false)
    expect(errors).toEqual([])
  })

  test('Monochrome and Neobrutalism are distinct monochrome systems', async ({ page }) => {
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()

    const accent = () =>
      page.evaluate(() => {
        const raw = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim()
        const hex = raw.match(/^#([0-9a-f]{6})$/i)?.[1]
        if (!hex) return null
        return [hex.slice(0, 2), hex.slice(2, 4), hex.slice(4, 6)].map((part) => parseInt(part, 16))
      })

    let colors = await accent()
    expect(colors).not.toBeNull()
    expect(colors?.[0]).toBe(colors?.[1])
    expect(colors?.[1]).toBe(colors?.[2])

    const monoRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    const monoHeadingWeight = await page
      .locator('h1')
      .first()
      .evaluate((el) => getComputedStyle(el).fontWeight)

    await page.getByRole('radio', { name: /Neobrutalism/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')
    colors = await accent()
    expect(colors).not.toBeNull()
    expect(colors?.[0]).toBe(colors?.[1])
    expect(colors?.[1]).toBe(colors?.[2])
    const neoRadius = await page
      .locator('button[data-variant="secondary"]')
      .first()
      .evaluate((el) => getComputedStyle(el).borderRadius)
    const neoHeadingWeight = await page
      .locator('h1')
      .first()
      .evaluate((el) => getComputedStyle(el).fontWeight)

    expect(monoRadius).not.toBe(neoRadius)
    expect(neoRadius).toBe('0px')
    expect(Number(neoHeadingWeight)).toBeGreaterThan(Number(monoHeadingWeight))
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
    await expect(pageA.locator('html')).toHaveAttribute('data-style', 'monochrome')

    const pageB = await context.newPage()
    await pageB.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(pageB.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await pageB.getByRole('radio', { name: /Neobrutalism/ }).check()

    // The open reader tab picks the change up live and keeps working.
    await expect(pageA.locator('html')).toHaveAttribute('data-style', 'neobrutalism')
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
    await page.getByRole('radio', { name: /Neobrutalism/ }).check()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')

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
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')

    // Mobile navigation on a phone viewport.
    await page.setViewportSize({ width: 430, height: 930 })
    await page.goto('/en-US', { waitUntil: 'domcontentloaded' })
    await page.getByRole('button', { name: 'Menu' }).click()
    const menu = page.getByRole('dialog')
    await expect(menu).toBeVisible()
    const menuRadius = await menu.evaluate((el) => getComputedStyle(el).borderRadius)
    expect(menuRadius).toBe('0px')
  })

  test('Neobrutalism keeps system, light, and dark themes working', async ({ page }) => {
    await page.goto('/en-US/settings', { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('button', { name: /Theme/ })).toBeEnabled()
    await page.getByRole('radio', { name: /Neobrutalism/ }).check()

    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-style', 'neobrutalism')
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    const themeColor = await page.locator('meta[name="theme-color"]').getAttribute('content')
    expect(themeColor).toBe('#0d0d0d')
    await page.screenshot({ path: 'artifacts/neobrutalism-dark-settings.png', fullPage: false })
    await page.getByRole('button', { name: /Theme/ }).click()
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await expect(page.getByRole('button', { name: /Theme: System/ })).toBeVisible()
  })
})
