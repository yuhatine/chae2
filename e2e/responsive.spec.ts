import {expect, test, type Page} from '@playwright/test';
import {collectErrors, expectNoHorizontalOverflow, mockImages} from './helpers';

const VIEWPORTS = [
  {name: 'small-phone', width: 360, height: 740},
  {name: 'phone', width: 390, height: 844},
  {name: 'tablet', width: 768, height: 1024},
  {name: 'laptop', width: 1280, height: 800},
  {name: 'wide', width: 1600, height: 1000}
];

async function firstSeriesPath(page: Page): Promise<string> {
  await page.goto('/en-US/search');
  await page.locator('main article a').first().click();
  await page.waitForURL(/\/en-US\/series\//);
  return new URL(page.url()).pathname;
}

test.describe('responsive layouts', () => {
  for (const viewport of VIEWPORTS) {
    test(`${viewport.name} has no horizontal overflow across key routes`, async ({page}) => {
      const errors = collectErrors(page);
      await mockImages(page);
      await page.setViewportSize({width: viewport.width, height: viewport.height});

      await page.goto('/en-US');
      await expect(page.getByRole('heading', {level: 1})).toBeVisible();
      await expectNoHorizontalOverflow(page);
      await page.screenshot({path: `artifacts/home-${viewport.name}.png`, fullPage: true});

      await page.goto('/en-US/search');
      await expect(page.getByRole('heading', {level: 1})).toBeVisible();
      await expectNoHorizontalOverflow(page);
      await page.screenshot({path: `artifacts/search-${viewport.name}.png`, fullPage: true});

      const seriesPath = await firstSeriesPath(page);
      await page.screenshot({path: `artifacts/series-${viewport.name}.png`, fullPage: true});
      await expectNoHorizontalOverflow(page);

      await page.goto(seriesPath);
      await page.locator('main ol li a').first().click();
      await page.waitForURL(/\/en-US\/reader\//);
      await expect(page.locator('.reader-surface img').first()).toBeVisible();
      await expectNoHorizontalOverflow(page);
      await page.screenshot({path: `artifacts/reader-${viewport.name}.png`, fullPage: false});

      await page.goto('/en-US/library');
      await expectNoHorizontalOverflow(page);

      await page.goto('/en-US/settings');
      await expect(page.getByRole('heading', {level: 1})).toBeVisible();
      await expectNoHorizontalOverflow(page);
      await page.screenshot({path: `artifacts/settings-${viewport.name}.png`, fullPage: true});

      expect(errors).toEqual([]);
    });
  }

  test('mobile navigation opens, is dismissible, and moves focus', async ({page}) => {
    await mockImages(page);
    await page.setViewportSize({width: 390, height: 844});
    await page.goto('/en-US');
    await page.getByRole('button', {name: 'Menu'}).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('link', {name: 'Search'})).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await expect(page.getByRole('button', {name: 'Menu'})).toBeFocused();
  });

  test('theme switching works in both directions and persists', async ({page}) => {
    await page.goto('/en-US');
    await page.getByRole('button', {name: /Theme/}).click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
    await page.getByRole('button', {name: /Theme/}).click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.screenshot({path: 'artifacts/home-dark.png', fullPage: true});
    await page.getByRole('button', {name: /Theme/}).click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  });

  test('keyboard focus is visible and skip link works', async ({page}) => {
    await page.goto('/en-US');
    await page.keyboard.press('Tab');
    const skip = page.getByRole('link', {name: 'Skip to content'});
    await expect(skip).toBeFocused();
    const outline = await skip.evaluate((element) => getComputedStyle(element).outlineWidth);
    expect(outline).not.toBe('0px');
    await page.keyboard.press('Enter');
    await expect(page.locator('#main')).toBeVisible();
  });

  test('reduced motion preference disables transitions', async ({page}) => {
    await page.emulateMedia({reducedMotion: 'reduce'});
    await page.goto('/en-US/settings');
    await page.getByLabel('Reduced motion').selectOption('always');
    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-motion', 'reduce');
  });
});