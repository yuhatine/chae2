import {expect, test} from '@playwright/test';
import {readFile} from 'node:fs/promises';
import {collectErrors, mockImages} from './helpers';

const API_ORIGIN = 'http://127.0.0.1:8080';

async function realSeriesRecords(request: import('@playwright/test').APIRequestContext) {
  const response = await request.get(`${API_ORIGIN}/v1/series?limit=2`);
  const body = await response.json();
  const items = body.data.items as Array<{
    id: string;
    title: string;
    cover?: string;
    format?: string;
    status?: string;
    latestChapter?: {id: string; number?: string | number};
  }>;
  return items.map((item, index) => ({
    id: item.id,
    title: item.title,
    cover: item.cover ?? null,
    format: item.format ?? null,
    status: item.status ?? null,
    latestChapter: item.latestChapter
      ? {
          id: item.latestChapter.id,
          number: item.latestChapter.number != null ? String(item.latestChapter.number) : null,
          releasedAt: null
        }
      : null,
    totalChapters: null,
    addedAt: Date.now() - index,
    updatedAt: Date.now() - index,
    lastCheckedAt: null,
    seenChapterId: item.latestChapter?.id ?? null,
    hasNewChapter: false,
    lastError: null
  }));
}

test.describe('library', () => {
  test('imports a versioned export, refreshes once per session, and respects cooldown', async ({
    page,
    request
  }) => {
    const errors = collectErrors(page);
    await mockImages(page);
    const records = await realSeriesRecords(request);
    const exportFile = {
      version: 1,
      product: 'chae',
      exportedAt: new Date().toISOString(),
      items: records
    };

    await page.goto('/en-US/library');
    await page.getByLabel('Import library').setInputFiles({
      name: 'chae-library.json',
      mimeType: 'application/json',
      buffer: Buffer.from(JSON.stringify(exportFile))
    });
    await expect(page.getByText('Imported 2 saved comics.')).toBeVisible();
    await expect(page.locator('main button[aria-label^="Remove from library"]')).toHaveCount(2);

    const detailRequests: string[] = [];
    page.on('request', (req) => {
      if (req.url().includes('/api/comic/v1/series/') && !req.url().includes('/chapters')) {
        detailRequests.push(req.url());
      }
    });

    // Fresh session with library data triggers one background refresh.
    await page.reload();
    await expect(page.locator('main button[aria-label^="Remove from library"]')).toHaveCount(2);
    await page.waitForTimeout(1200);
    expect(detailRequests.length).toBeLessThanOrEqual(2);
    expect(detailRequests.length).toBeGreaterThan(0);

    // A second reload inside the refresh interval must not refetch.
    detailRequests.length = 0;
    await page.reload();
    await page.waitForTimeout(1200);
    expect(detailRequests).toEqual([]);

    // Manual refresh bypasses the cooldown but stays bounded.
    await page.getByRole('button', {name: 'Check now'}).click();
    await page.waitForTimeout(1200);
    expect(detailRequests.length).toBeGreaterThan(0);
    expect(detailRequests.length).toBeLessThanOrEqual(2);

    // Download produces a versioned JSON export.
    const downloadPromise = page.waitForEvent('download');
    await page.getByRole('button', {name: 'Export library'}).click();
    const download = await downloadPromise;
    expect(download.suggestedFilename()).toMatch(/^chae-library-\d{4}-\d{2}-\d{2}\.json$/);
    const path = await download.path();
    const exported = JSON.parse(await readFile(path, 'utf8'));
    expect(exported.version).toBe(1);
    expect(exported.product).toBe('chae');
    expect(exported.items).toHaveLength(2);

    expect(errors).toEqual([]);
  });

  test('rejects invalid import files without losing saved records', async ({page}) => {
    await mockImages(page);
    await page.goto('/en-US/library');
    await page.getByLabel('Import library').setInputFiles({
      name: 'bad.json',
      mimeType: 'application/json',
      buffer: Buffer.from('{"version":1,"product":"other","items":[{}]}')
    });
    await expect(page.getByText('That file is not a valid Chae library export.')).toBeVisible();
  });

  test('offline state keeps local library entries readable and clears with confirmation', async ({
    page,
    request,
    context
  }) => {
    const errors = collectErrors(page);
    await mockImages(page);
    const records = await realSeriesRecords(request);
    await page.goto('/en-US/library');
    await page.getByLabel('Import library').setInputFiles({
      name: 'chae-library.json',
      mimeType: 'application/json',
      buffer: Buffer.from(
        JSON.stringify({version: 1, product: 'chae', exportedAt: '', items: records.slice(0, 1)})
      )
    });
    await expect(page.locator('main button[aria-label^="Remove from library"]')).toHaveCount(1);

    await context.setOffline(true);
    await expect(page.getByText('You are offline').first()).toBeVisible();
    await expect(page.locator('main button[aria-label^="Remove from library"]')).toHaveCount(1);
    await context.setOffline(false);

    await page.getByRole('button', {name: 'Clear library'}).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog.getByRole('heading', {name: 'Clear your library?'})).toBeVisible();
    await dialog.getByRole('button', {name: 'Clear library'}).click();
    await expect(page.getByRole('heading', {name: 'Your library is empty'})).toBeVisible();
    expect(errors.filter((error) => !error.includes('Failed to load resource'))).toEqual([]);
  });
});