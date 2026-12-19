import {expect, test} from '@playwright/test';
import {mockImages} from './helpers';

test.describe('Data Saver network behavior', () => {
  test('reduces speculative page requests and persists preference', async ({page}) => {
    const imageUrls = await mockImages(page);

    // Default mode prefetches the next page (prefetch = 1).
    await page.goto('/en-US/search');
    await page.locator('main article a').first().click();
    await page.waitForURL(/\/en-US\/series\//);
    await page.locator('main ol li a').first().click();
    await page.waitForURL(/\/en-US\/reader\//);
    await expect.poll(() => imageUrls.length).toBeGreaterThan(0);
    await page.waitForTimeout(600);
    const regularRequests = imageUrls.length;

    // Enable Data Saver in settings.
    await page.goto('/en-US/settings');
    await page.getByRole('switch', {name: 'Data Saver'}).check();
    await page.reload();
    await expect(page.getByRole('switch', {name: 'Data Saver'})).toBeChecked();
    const saved = await page.evaluate(() => localStorage.getItem('chae-preferences'));
    expect(saved).toContain('"dataSaver":true');

    imageUrls.length = 0;
    await page.goto('/en-US/search');
    await page.locator('main article a').first().click();
    await page.waitForURL(/\/en-US\/series\//);
    await page.locator('main ol li a').first().click();
    await page.waitForURL(/\/en-US\/reader\//);
    await expect(page.getByText('Data Saver is on.', {exact: false})).toBeVisible();
    await expect.poll(() => imageUrls.length).toBeGreaterThan(0);
    await page.waitForTimeout(800);
    const dataSaverRequests = imageUrls.length;

    expect(regularRequests).toBeGreaterThanOrEqual(2);
    expect(dataSaverRequests).toBeLessThan(regularRequests);
  });
});