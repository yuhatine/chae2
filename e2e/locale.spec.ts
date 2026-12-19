import {expect, test} from '@playwright/test';
import {mockImages} from './helpers';

const baseURL = 'http://127.0.0.1:3000';

test.describe('locale negotiation and persistence', () => {
  for (const [browserLocale, expected] of [
    ['en-US', '/en-US'],
    ['id-ID', '/id-ID'],
    ['ja-JP', '/ja-JP'],
    ['es-ES', '/es-ES'],
    ['fr-FR', '/en-US']
  ] as const) {
    test(`redirects / for browser locale ${browserLocale}`, async ({browser}) => {
      const context = await browser.newContext({locale: browserLocale});
      const page = await context.newPage();
      await mockImages(page);
      await page.goto('/', {waitUntil: 'domcontentloaded'});
      await page.waitForURL(`**${expected}`);
      expect(new URL(page.url()).pathname).toBe(expected);
      await expect(page.locator('html')).toHaveAttribute('lang', expected.slice(1));
      await context.close();
    });
  }

  test('a saved locale cookie overrides Accept-Language', async ({browser}) => {
    const context = await browser.newContext({
      baseURL,
      locale: 'id-ID'
    });
    await context.addCookies([{name: 'NEXT_LOCALE', value: 'ja-JP', url: baseURL}]);
    const page = await context.newPage();
    await mockImages(page);
    await page.goto('/', {waitUntil: 'domcontentloaded'});
    await page.waitForURL('**/ja-JP');
    await expect(page.locator('html')).toHaveAttribute('lang', 'ja-JP');
    await context.close();
  });

  test('explicit language selection persists in the cookie and URL', async ({page, context}) => {
    await mockImages(page);
    await page.goto('/en-US/settings', {waitUntil: 'domcontentloaded'});
    await page.getByLabel('Language').selectOption('es-ES');
    await page.waitForURL('**/es-ES/settings');
    await expect(page.locator('html')).toHaveAttribute('lang', 'es-ES');
    const cookies = await context.cookies();
    expect(cookies.find((cookie) => cookie.name === 'NEXT_LOCALE')?.value).toBe('es-ES');

    await page.reload({waitUntil: 'domcontentloaded'});
    expect(new URL(page.url()).pathname).toBe('/es-ES/settings');
    await expect(page.getByRole('heading', {level: 1})).toContainText('Ajustes');
  });

  test('locale routes render their own translated navigation', async ({page}) => {
    await mockImages(page);
    await page.goto('/ja-JP', {waitUntil: 'domcontentloaded'});
    await expect(page.getByRole('navigation', {name: 'メインナビゲーション'})).toBeVisible();
    await page.goto('/id-ID', {waitUntil: 'domcontentloaded'});
    await expect(page.getByRole('navigation', {name: 'Navigasi utama'})).toBeVisible();
  });
});