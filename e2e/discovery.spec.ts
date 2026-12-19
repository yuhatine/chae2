import {expect, test} from '@playwright/test';
import {
  assertImageRequestsThroughProxy,
  collectErrors,
  expectNoHorizontalOverflow,
  mockImages
} from './helpers';

const APP_ORIGIN = 'http://127.0.0.1:3000';

test.describe('discovery, search, and series detail', () => {
  test('home renders discovery sections with API-proxied images', async ({page}) => {
    const errors = collectErrors(page);
    const imageUrls = await mockImages(page);
    await page.goto('/en-US');
    await expect(page.getByRole('heading', {level: 1, name: 'Discover'})).toBeVisible();
    await expect(page.getByRole('heading', {name: 'Recommended reading'})).toBeVisible();
    await expect(page.getByRole('heading', {name: 'Latest updates'})).toBeVisible();
    // Wait for at least one cover to render.
    await expect
      .poll(async () => page.locator('img[src*="/cdn-img/proxy/"]').count())
      .toBeGreaterThan(0);
    assertImageRequestsThroughProxy(imageUrls, APP_ORIGIN);
    await expectNoHorizontalOverflow(page);
    expect(errors).toEqual([]);
  });

  test('search filters, sorting, and pagination preserve URL state', async ({page}) => {
    const errors = collectErrors(page);
    const imageUrls = await mockImages(page);
    await page.goto('/en-US/search');
    await expect(page.getByRole('heading', {level: 1, name: 'Search'})).toBeVisible();
    await expect(page.locator('main article').first()).toBeVisible();

    await page.getByLabel('Sort by').selectOption('rating');
    await page.getByLabel('Direction').selectOption('desc');
    await page.getByRole('button', {name: 'Show results'}).click();
    await page.waitForURL('**/search?sort=rating&sort_order=desc');
    await expect(page.locator('main article').first()).toBeVisible();

    await page.getByLabel('Format', {exact: true}).selectOption('manhwa');
    await page.getByRole('button', {name: 'Show results'}).click();
    await page.waitForURL(
      (url) =>
        url.pathname.endsWith('/search') &&
        url.searchParams.get('sort') === 'rating' &&
        url.searchParams.get('sort_order') === 'desc' &&
        url.searchParams.get('format') === 'manhwa'
    );

    const next = page.getByRole('link', {name: 'Next page'});
    if ((await next.count()) > 0) {
      await next.click();
      await page.waitForURL(/page=2/);
      await expect(page.getByText('Page 2').first()).toBeVisible();
    }

    await page.getByRole('button', {name: 'Clear filters'}).click();
    await page.waitForURL('**/search');
    await page.goto('/en-US/search?q=' + encodeURIComponent('zzzzzzzz-no-such-comic-zzzzzzzz'));
    await expect(page.getByRole('heading', {name: 'No comics match these filters'})).toBeVisible();
    assertImageRequestsThroughProxy(imageUrls, APP_ORIGIN);
    expect(errors).toEqual([]);
  });

  test('mobile filters open in an accessible dialog and close with Escape', async ({page}) => {
    await mockImages(page);
    await page.setViewportSize({width: 390, height: 844});
    await page.goto('/en-US/search');
    await page.getByRole('button', {name: 'Open filters'}).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('button', {name: 'Show results'})).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await expectNoHorizontalOverflow(page);
  });

  test('series detail shows metadata, chapters, similar comics, and saves to library', async ({
    page
  }) => {
    const errors = collectErrors(page);
    const imageUrls = await mockImages(page);
    await page.goto('/en-US/search');
    await page.locator('main article a').first().click();
    await page.waitForURL(/\/en-US\/series\//);

    await expect(page.getByRole('link', {name: 'Back to Discover'})).toBeVisible();
    await expect(page.getByRole('heading', {level: 1})).toBeVisible();
    await expect(page.getByRole('heading', {name: 'Chapters'})).toBeVisible();
    await expect(page.getByRole('heading', {name: 'Reader reviews'})).toBeVisible();
    await expect(page.getByRole('heading', {name: 'Similar comics'})).toBeVisible();

    const saveButton = page.getByRole('button', {name: 'Save to library'});
    await saveButton.click();
    await expect(page.getByRole('button', {name: 'In your library'})).toBeVisible();
    await page.reload();
    await expect(page.getByRole('button', {name: 'In your library'})).toBeVisible();

    await page.goto('/en-US/library');
    await expect(page.getByText('Saved comics, refreshed quietly in the background.')).toBeVisible();
    await expect(page.locator('main li').first()).toBeVisible();

    assertImageRequestsThroughProxy(imageUrls, APP_ORIGIN);
    expect(errors).toEqual([]);
  });

  test('popular periods and recommendation collections load real API data', async ({page}) => {
    await mockImages(page);
    await page.goto('/en-US/popular');
    const heading = page.getByRole('heading', {level: 1, name: 'Popular'});
    await expect(heading).toBeVisible();
    // Wait for hydration before client-side navigation.
    await expect(page.getByRole('button', {name: /Theme/})).toBeEnabled();
    const weekly = page.getByRole('link', {name: 'This week'});
    await expect(weekly).toBeVisible();
    await weekly.click();
    await page.waitForURL('**/popular?period=weekly');
    await expect(page.locator('main article').first()).toBeVisible();

    await page.goto('/en-US/recommendations');
    await expect(page.getByRole('heading', {level: 1, name: 'Collections'})).toBeVisible();
    const collection = page.locator('main ul li a').first();
    if ((await collection.count()) > 0) {
      await collection.click();
      await page.waitForURL(/\/recommendations\//);
      await expect(page.getByRole('link', {name: 'All collections'})).toBeVisible();
    }
  });
});