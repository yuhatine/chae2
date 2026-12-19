import { expect, test, type Page } from '@playwright/test'
import { spawn, type ChildProcess } from 'node:child_process'
import { FIXTURE_CHAPTER_ID, FIXTURE_SERIES_ID, libraryFixtureItems } from './fixtures/visual.mjs'

type Style = 'monochrome' | 'neobrutalism'

const APP = 'http://127.0.0.1:3100'
const FIXTURE_API = 'http://127.0.0.1:8099'

const VIEWPORTS = [
  { name: 'laptop', width: 1366, height: 768 },
  { name: 'large-phone', width: 430, height: 930 }
]

let fixtureServer: ChildProcess | undefined
let appServer: ChildProcess | undefined

async function waitReady(url: string) {
  for (let attempt = 0; attempt < 60; attempt++) {
    try {
      const response = await fetch(url)
      if (response.ok) return
    } catch {
      // not ready yet
    }
    await new Promise((resolve) => setTimeout(resolve, 250))
  }
  throw new Error(`server not ready: ${url}`)
}

test.beforeAll(async () => {
  fixtureServer = spawn('node', ['scripts/fixture-server.mjs', '8099'], { stdio: 'inherit' })
  await waitReady(`${FIXTURE_API}/v1/home`)

  appServer = spawn('node', ['node_modules/next/dist/bin/next', 'start', '-p', '3100'], {
    stdio: 'inherit',
    env: { ...process.env, API_BASE_URL: FIXTURE_API, PORT: '3100' }
  })
  await waitReady(`${APP}/en-US`)
})

test.afterAll(() => {
  appServer?.kill()
  fixtureServer?.kill()
})

test.use({ baseURL: APP })

function coverSvg(seed: string): string {
  const tone = 150 + (seed.charCodeAt(0) % 40)
  const accent = 70 + (seed.charCodeAt(5) % 30)
  return `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="600" viewBox="0 0 400 600">
    <rect width="400" height="600" fill="rgb(${tone},${tone},${tone - 4})"/>
    <rect x="28" y="28" width="344" height="544" fill="none" stroke="rgb(${accent},${accent},${accent})" stroke-width="4"/>
    <rect x="52" y="340" width="296" height="18" fill="rgb(${accent},${accent},${accent})"/>
    <rect x="52" y="378" width="220" height="12" fill="rgb(${accent + 30},${accent + 30},${accent + 28})"/>
    <rect x="52" y="406" width="260" height="12" fill="rgb(${accent + 30},${accent + 30},${accent + 28})"/>
  </svg>`
}

async function prepare(page: Page, style: Style, theme: 'light' | 'dark' = 'light') {
  await page.addInitScript(
    ([persistedStyle, persistedTheme]) => {
      localStorage.setItem(
        'chae-preferences',
        JSON.stringify({
          state: { visualStyle: persistedStyle, theme: persistedTheme },
          version: 2
        })
      )
    },
    [style, theme]
  )
  await page.route('**/cdn-img/proxy/**', async (route) => {
    const hash = route.request().url().split('/').pop() ?? 'A'
    await route.fulfill({ status: 200, contentType: 'image/svg+xml', body: coverSvg(hash) })
  })
}

async function snapshot(page: Page, name: string) {
  // Only the viewport is captured, so above-the-fold images must be complete.
  await page.waitForLoadState('networkidle')
  await page.waitForFunction(() => {
    const images = Array.from(document.images).filter((image) => {
      const rect = image.getBoundingClientRect()
      return rect.top < window.innerHeight && rect.bottom > 0
    })
    return images.every((image) => image.complete && image.naturalWidth > 0)
  })
  await page.evaluate(async () => {
    window.scrollTo(0, 0)
    const images = Array.from(document.images).filter((image) => {
      const rect = image.getBoundingClientRect()
      return rect.top < window.innerHeight && rect.bottom > 0
    })
    await Promise.all(
      images.map((image) => (image.decode ? image.decode().catch(() => undefined) : undefined))
    )
  })
  await page.waitForTimeout(400)
  await expect(page).toHaveScreenshot(name, {
    animations: 'disabled',
    caret: 'hide',
    maxDiffPixelRatio: 0.02
  })
}

for (const style of ['monochrome', 'neobrutalism'] as const) {
  for (const viewport of VIEWPORTS) {
    test(`${style} shell at ${viewport.name}`, async ({ page }) => {
      await prepare(page, style)
      await page.setViewportSize({ width: viewport.width, height: viewport.height })

      await page.goto('/en-US')
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
      await expect(page.locator('img[src*="/cdn-img/proxy/"]').first()).toBeVisible()
      await snapshot(page, `${style}-home-${viewport.name}.png`)

      await page.goto('/en-US/settings')
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
      await expect(
        page.getByRole('radio', { name: /Monochrome|Neobrutalism/ }).first()
      ).toBeVisible()
      await snapshot(page, `${style}-settings-${viewport.name}.png`)
    })
  }

  test(`${style} detail and reader at laptop`, async ({ page }) => {
    await prepare(page, style)
    await page.setViewportSize({ width: 1366, height: 768 })

    await page.goto(`/en-US/series/${FIXTURE_SERIES_ID}`)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Chapters' })).toBeVisible()
    await snapshot(page, `${style}-series-laptop.png`)

    await page.goto(`/en-US/reader/${FIXTURE_SERIES_ID}/${FIXTURE_CHAPTER_ID}`)
    await expect(page.locator('.reader-surface img').first()).toBeVisible()
    await page.waitForTimeout(500)
    await snapshot(page, `${style}-reader-laptop.png`)
    await page.getByRole('button', { name: 'Controls' }).click()
    await expect(page.getByRole('dialog')).toBeVisible()
    await page.waitForTimeout(300)
    await snapshot(page, `${style}-reader-controls-laptop.png`)
  })

  test(`${style} library with saved comics at laptop`, async ({ page }) => {
    await prepare(page, style)
    await page.setViewportSize({ width: 1366, height: 768 })
    await page.goto('/en-US/library')
    await page.getByLabel('Import library').setInputFiles({
      name: 'chae-library.json',
      mimeType: 'application/json',
      buffer: Buffer.from(
        JSON.stringify({
          version: 1,
          product: 'chae',
          exportedAt: '2026-12-18T00:00:00.000Z',
          items: libraryFixtureItems()
        })
      )
    })
    await expect(page.locator('main button[aria-label^="Remove from library"]')).toHaveCount(2)
    await page.waitForTimeout(300)
    await snapshot(page, `${style}-library-laptop.png`)
  })

  test(`${style} dark home at laptop`, async ({ page }) => {
    await prepare(page, style, 'dark')
    await page.setViewportSize({ width: 1366, height: 768 })
    await page.goto('/en-US')
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    await snapshot(page, `${style}-home-dark-laptop.png`)
  })
}
