import { expect, type Page, type Route } from '@playwright/test'

// A 1x1 JPEG used to keep browser tests fast and deterministic while the
// request URL still points at the real API image proxy origin.
const TINY_JPEG = Buffer.from(
  '/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0aHBwcJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/wAALCAABAAEBAREA/8QAFAABAAAAAAAAAAAAAAAAAAAACf/EABQQAQAAAAAAAAAAAAAAAAAAAAD/2gAIAQEAAD8AKp//2Q==',
  'base64'
)

/** Fulfils all image proxy requests locally so tests stay deterministic. */
export async function mockImages(page: Page): Promise<string[]> {
  const urls: string[] = []
  await page.route('**/cdn-img/proxy/**', async (route: Route) => {
    urls.push(route.request().url())
    await route.fulfill({
      status: 200,
      contentType: 'image/jpeg',
      headers: { 'cache-control': 'no-store' },
      body: TINY_JPEG
    })
  })
  return urls
}

/** Collects uncaught page errors and console errors for assertion. */
export function collectErrors(page: Page): string[] {
  const errors: string[] = []
  page.on('pageerror', (error) => errors.push(`pageerror: ${error.message}`))
  page.on('console', (message) => {
    if (message.type() === 'error') {
      errors.push(`console: ${message.text()}`)
    }
  })
  return errors
}

export async function expectNoHorizontalOverflow(page: Page) {
  const overflow = await page.evaluate(() => ({
    scrollWidth: document.documentElement.scrollWidth,
    clientWidth: document.documentElement.clientWidth
  }))
  expect(
    overflow.scrollWidth,
    `horizontal overflow: ${overflow.scrollWidth} > ${overflow.clientWidth}`
  ).toBeLessThanOrEqual(overflow.clientWidth + 1)
}

/** All image requests must target the app's image gateway proxy route. */
export function assertImageRequestsThroughProxy(urls: string[], appOrigin: string) {
  for (const url of urls) {
    if (!url.startsWith(`${appOrigin}/cdn-img/proxy/`)) {
      throw new Error(`image request escaped the image gateway: ${url}`)
    }
  }
}
