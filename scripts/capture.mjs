// Visual capture utility for Chae. Screenshots go to artifacts/ (gitignored).
//
// Usage: node scripts/capture.mjs [--style monochrome|neobrutalism] [--theme light|dark]
//                                 [--out artifacts/stage2-before] [--viewports all|small]
import { chromium } from '@playwright/test'
import { mkdir } from 'node:fs/promises'

const args = process.argv.slice(2)
function argValue(name, fallback) {
  const index = args.indexOf(name)
  return index >= 0 && args[index + 1] ? args[index + 1] : fallback
}

const style = argValue('--style', 'monochrome')
const theme = argValue('--theme', 'light')
const out = argValue('--out', 'artifacts/stage2-before')
const onlySmall = args.includes('--viewports small')

const BASE = 'http://127.0.0.1:3000'
const API = 'http://127.0.0.1:8080'

const VIEWPORTS = onlySmall
  ? [
      { name: 'small-phone', width: 360, height: 800 },
      { name: 'large-phone', width: 430, height: 930 }
    ]
  : [
      { name: 'small-phone', width: 360, height: 800 },
      { name: 'large-phone', width: 430, height: 930 },
      { name: 'tablet', width: 768, height: 1024 },
      { name: 'laptop', width: 1366, height: 768 },
      { name: 'wide', width: 1600, height: 1000 }
    ]

async function apiGet(path) {
  const response = await fetch(`${API}/v1${path}`)
  const body = await response.json()
  if (body.ok !== true) throw new Error(`API ${path} failed`)
  return body.data
}

const series = await apiGet('/series?limit=1')
const seriesId = series.items[0].id
const chapters = await apiGet(`/series/${seriesId}/chapters?limit=1`)
const chapterId = chapters.items[0].id
const exportItems = (await apiGet('/series?limit=2')).items.map((item, index) => ({
  id: item.id,
  title: item.title,
  cover: item.cover ?? null,
  format: item.format ?? null,
  status: item.status ?? null,
  latestChapter: item.latestChapter
    ? { id: item.latestChapter.id, number: item.latestChapter.number ?? null, releasedAt: null }
    : null,
  totalChapters: item.totalChapters ?? null,
  addedAt: Date.now() - index,
  updatedAt: Date.now() - index,
  lastCheckedAt: Date.now() - index,
  seenChapterId: item.latestChapter?.id ?? null,
  hasNewChapter: false,
  lastError: null
}))

const browser = await chromium.launch()
const context = await browser.newContext({
  viewport: { width: 1366, height: 768 },
  locale: 'en-US'
})
await context.addInitScript(
  ([persistedStyle, persistedTheme]) => {
    const raw = localStorage.getItem('chae-preferences')
    const state = raw ? (JSON.parse(raw)?.state ?? {}) : {}
    state.visualStyle = persistedStyle
    state.theme = persistedTheme
    localStorage.setItem('chae-preferences', JSON.stringify({ state, version: 2 }))
  },
  [style, theme]
)
const page = await context.newPage()

async function shoot(viewport, name, path, { wait = 500, fullPage = true } = {}) {
  await page.setViewportSize({ width: viewport.width, height: viewport.height })
  await page.goto(`${BASE}${path}`, { waitUntil: 'load' })
  await page.waitForTimeout(wait)
  await page.screenshot({ path: `${out}/${name}-${viewport.name}.png`, fullPage })
}

await mkdir(out, { recursive: true })

for (const viewport of VIEWPORTS) {
  await shoot(viewport, 'home', '/en-US')
  await shoot(viewport, 'search', '/en-US/search')
  await shoot(viewport, 'series', `/en-US/series/${seriesId}`)
  await shoot(viewport, 'library', '/en-US/library')
  await shoot(viewport, 'settings', '/en-US/settings')
  await shoot(viewport, 'reader', `/en-US/reader/${seriesId}/${chapterId}`, {
    wait: 1500,
    fullPage: false
  })
}

// Seed the library and capture it once with content.
await page.setViewportSize({ width: 1366, height: 768 })
await page.goto(`${BASE}/en-US/library`, { waitUntil: 'load' })
await page.getByLabel('Import library').setInputFiles({
  name: 'chae-library.json',
  mimeType: 'application/json',
  buffer: Buffer.from(
    JSON.stringify({ version: 1, product: 'chae', exportedAt: '', items: exportItems })
  )
})
await page.waitForTimeout(700)
await page.screenshot({ path: `${out}/library-content-laptop.png`, fullPage: true })

// Reader controls dialog, at laptop and phone.
await page.goto(`${BASE}/en-US/reader/${seriesId}/${chapterId}`, { waitUntil: 'load' })
await page.locator('.reader-surface img').first().waitFor({ timeout: 15000 })
await page.getByRole('button', { name: 'Controls' }).click()
await page.getByRole('dialog').waitFor()
await page.screenshot({ path: `${out}/reader-controls-laptop.png`, fullPage: false })
await page.keyboard.press('Escape')

await page.setViewportSize({ width: 430, height: 930 })
await page.goto(`${BASE}/en-US/library`, { waitUntil: 'load' })
await page.getByRole('button', { name: 'Menu' }).click()
await page.getByRole('dialog').waitFor()
await page.screenshot({ path: `${out}/mobile-menu-large-phone.png`, fullPage: false })
await page.keyboard.press('Escape')

// Empty, error, and not-found states.
await page.setViewportSize({ width: 1366, height: 768 })
await page.goto(`${BASE}/en-US/does-not-exist-404`, { waitUntil: 'load' })
await page.waitForTimeout(300)
await page.screenshot({ path: `${out}/not-found-laptop.png`, fullPage: false })

// Dark theme sample.
await page.addInitScript(() => {
  const raw = localStorage.getItem('chae-preferences')
  const state = raw ? (JSON.parse(raw)?.state ?? {}) : {}
  state.theme = 'dark'
  localStorage.setItem('chae-preferences', JSON.stringify({ state, version: 2 }))
})
await page.goto(`${BASE}/en-US`, { waitUntil: 'load' })
await page.waitForTimeout(500)
await page.screenshot({ path: `${out}/home-dark-laptop.png`, fullPage: true })

await browser.close()
console.log(`captured ${out}`)
