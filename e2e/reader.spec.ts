import { expect, test, type Page } from '@playwright/test'
import { collectErrors, expectNoHorizontalOverflow, mockImages } from './helpers'

async function openFirstChapter(page: Page): Promise<string> {
  await page.goto('/en-US/search')
  await page.locator('main article a').first().click()
  await page.waitForURL(/\/en-US\/series\//)
  const chapter = page.locator('main ol li a').first()
  await chapter.click()
  await page.waitForURL(/\/en-US\/reader\//)
  return new URL(page.url()).pathname.split('/').slice(-1)[0] ?? ''
}

test.describe('reader', () => {
  test('loads page one with priority and keeps requests bounded', async ({ page }) => {
    const errors = collectErrors(page)
    const imageUrls = await mockImages(page)
    await openFirstChapter(page)
    await expect(page.locator('img[fetchpriority="high"]').first()).toBeVisible()
    await expect(page.locator('.reader-surface')).toBeVisible()
    await expect(page.getByText(/Page \d+ of \d+/).first()).toBeVisible()
    expect(errors).toEqual([])
    for (const url of imageUrls) {
      expect(url).toMatch(/^http:\/\/127\.0\.0\.1:3000\/cdn-img\/proxy\//)
    }
  })

  test('saves progress and offers resume after reload', async ({ page }) => {
    const imageUrls = await mockImages(page)
    await openFirstChapter(page)
    await page.locator('#page-2').scrollIntoViewIfNeeded()
    await page.waitForTimeout(900) // debounce for progress persistence

    await page.reload()
    const resume = page.getByRole('region', { name: 'Continue where you stopped' })
    await expect(resume).toBeVisible()
    await resume.getByRole('button', { name: /Continue at page/ }).click()
    await expect(resume).toBeHidden()
    expect(imageUrls.length).toBeGreaterThan(0)
  })

  test('paged layout navigates with buttons and keyboard', async ({ page }) => {
    await mockImages(page)
    await openFirstChapter(page)
    await page.getByRole('button', { name: 'Controls' }).click()
    await page.getByRole('dialog').getByLabel('Layout').selectOption('paged')
    await page
      .getByRole('dialog')
      .getByRole('button', { name: 'Close', exact: true })
      .last()
      .click()
    await expect(page.getByRole('dialog')).toBeHidden()

    await page.keyboard.press('ArrowRight')
    await expect(page.getByText('Page 2 of').first()).toBeVisible()
    await page.getByRole('button', { name: 'Next page' }).click()
    await expect(page.getByText('Page 3 of').first()).toBeVisible()
    await page.keyboard.press('PageUp')
    await expect(page.getByText('Page 2 of').first()).toBeVisible()
  })

  test('auto-scroll starts, pauses, and cleans up', async ({ page }) => {
    await mockImages(page)
    await openFirstChapter(page)
    await page.getByRole('button', { name: 'Controls' }).click()
    const dialog = page.getByRole('dialog')
    await dialog.getByRole('button', { name: 'Start' }).click()
    await expect(dialog.getByRole('button', { name: 'Pause' })).toBeVisible()
    const first = await page.evaluate(() => window.scrollY)
    await page.waitForTimeout(600)
    const later = await page.evaluate(() => window.scrollY)
    expect(later).toBeGreaterThan(first)

    await dialog.getByRole('button', { name: 'Pause' }).click()
    await expect(dialog.getByRole('button', { name: 'Resume' })).toBeVisible()
    const paused = await page.evaluate(() => window.scrollY)
    await page.waitForTimeout(400)
    expect(await page.evaluate(() => window.scrollY)).toBe(paused)

    await page
      .getByRole('dialog')
      .getByRole('button', { name: 'Close', exact: true })
      .last()
      .click()
    expect(new URL(page.url()).pathname).toContain('/en-US/reader/')
  })

  test('speed changes apply immediately', async ({ page }) => {
    await mockImages(page)
    await openFirstChapter(page)
    await page.getByRole('button', { name: 'Controls' }).click()
    const dialog = page.getByRole('dialog')
    await dialog.getByRole('button', { name: 'Start' }).click()
    await page.waitForTimeout(300)
    const slow = await page.evaluate(() => window.scrollY)
    await dialog.getByRole('slider').focus()
    await page.keyboard.press('End')
    await page.waitForTimeout(600)
    const fast = await page.evaluate(() => window.scrollY)
    expect(fast - slow).toBeGreaterThan(10)
    await dialog.getByRole('button', { name: 'Stop' }).click()
    await expect(dialog.getByRole('button', { name: 'Start' })).toBeVisible()
  })

  test('pinch zoom is opt-in and zoom controls work only when enabled', async ({ page }) => {
    await mockImages(page)
    await page.goto('/en-US/settings')
    await expect(page.getByRole('switch', { name: 'Pinch zoom' })).not.toBeChecked()

    await openFirstChapter(page)
    await page.getByRole('button', { name: 'Controls' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog.getByRole('button', { name: 'Zoom in' })).toHaveCount(0)
    await dialog.getByRole('switch', { name: 'Pinch zoom' }).check()
    await expect(dialog.getByRole('button', { name: 'Zoom in' })).toBeVisible()
    const before = await page.evaluate(() => {
      const image = document.querySelector('.reader-surface img')
      return image ? image.getBoundingClientRect().width : 0
    })
    await dialog.getByRole('button', { name: 'Zoom in' }).click()
    const after = await page.evaluate(() => {
      const image = document.querySelector('.reader-surface img')
      return image ? image.getBoundingClientRect().width : 0
    })
    expect(after).toBeGreaterThan(before)
    await page
      .getByRole('dialog')
      .getByRole('button', { name: 'Close', exact: true })
      .last()
      .click()
  })

  test('reader keyboard help dialog documents shortcuts', async ({ page }) => {
    await mockImages(page)
    await openFirstChapter(page)
    await page.getByRole('button', { name: 'Keyboard shortcuts' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog.getByRole('heading', { name: 'Reader shortcuts' })).toBeVisible()
    await expect(dialog.getByText('Next page')).toBeVisible()
    await page.keyboard.press('Escape')
    await expect(dialog).toBeHidden()
  })

  test('chapter navigation and back-to-series work', async ({ page }) => {
    await mockImages(page)
    await openFirstChapter(page)
    const back = page.getByRole('link', { name: 'Back to series' })
    await expect(back).toBeVisible()
    await back.click()
    await page.waitForURL(/\/en-US\/series\//)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
  })

  test('no page errors and no horizontal overflow in vertical reading', async ({ page }) => {
    const errors = collectErrors(page)
    await mockImages(page)
    await openFirstChapter(page)
    await page.locator('#page-2').scrollIntoViewIfNeeded()
    await expectNoHorizontalOverflow(page)
    expect(errors).toEqual([])
  })
})
