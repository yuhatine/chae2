import { expect, test, type Page } from '@playwright/test'
import { mockImages } from './helpers'

async function openFirstChapter(page: Page) {
  await page.goto('/en-US/search', { waitUntil: 'domcontentloaded' })
  await page.locator('main article a').first().click()
  await page.waitForURL(/\/en-US\/series\//)
  await page.locator('main ol li a').first().click()
  await page.waitForURL(/\/en-US\/reader\//)
  await expect(page.locator('.reader-surface')).toBeVisible()
}

async function chapterImageHashes(page: Page): Promise<Set<string>> {
  const chapterId = page.url().split('/').pop() ?? ''
  const response = await page.request.get(`http://127.0.0.1:8080/v1/chapters/${chapterId}`)
  const body = await response.json()
  const images: Array<{ url: string }> = body.data?.images ?? []
  return new Set(images.map((image) => image.url.split('/').pop() ?? ''))
}

function uniqueRequested(imageUrls: string[], hashes: Set<string>): number {
  return new Set(
    imageUrls.map((url) => url.split('/').pop() ?? '').filter((hash) => hashes.has(hash))
  ).size
}

test.describe('Data Saver network behavior', () => {
  test('reduces speculative page requests and persists preference', async ({ page }) => {
    const imageUrls = await mockImages(page)
    await page.addInitScript(() => {
      if (!localStorage.getItem('chae-preferences')) {
        localStorage.setItem(
          'chae-preferences',
          JSON.stringify({ state: { readerLayout: 'paged', prefetch: 1 }, version: 2 })
        )
      }
    })

    await openFirstChapter(page)
    await expect(page.getByText('Page 1 of', { exact: false }).first()).toBeVisible()
    const regularHashes = await chapterImageHashes(page)
    await expect
      .poll(() => uniqueRequested(imageUrls, regularHashes), { timeout: 8000 })
      .toBeGreaterThanOrEqual(2)
    const regularRequests = uniqueRequested(imageUrls, regularHashes)

    // Enable Data Saver in settings.
    await page.goto('/en-US/settings')
    await page.getByRole('switch', { name: 'Data Saver' }).check()
    await page.reload()
    await expect(page.getByRole('switch', { name: 'Data Saver' })).toBeChecked()
    const saved = await page.evaluate(() => localStorage.getItem('chae-preferences'))
    expect(saved).toContain('"dataSaver":true')

    imageUrls.length = 0
    await openFirstChapter(page)
    const saverHashes = await chapterImageHashes(page)
    await expect(page.getByText('Data Saver is on.', { exact: false })).toBeVisible()
    await expect.poll(() => imageUrls.length).toBeGreaterThan(0)
    await page.waitForTimeout(900)
    const dataSaverRequests = uniqueRequested(imageUrls, saverHashes)

    expect(regularRequests).toBeGreaterThanOrEqual(2)
    expect(dataSaverRequests).toBeLessThanOrEqual(1)
    expect(dataSaverRequests).toBeLessThan(regularRequests)
  })
})
