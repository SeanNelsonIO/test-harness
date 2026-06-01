import { chromium } from '@playwright/test';
import { createTestContext, WireMockHarness } from '@pip/js-harness';
import { claimantIdFor } from './fixtures';

describe('Playwright UI — GET /ui/claim/:claimantId', () => {
  test('page renders claimant data returned by the stub', async () => {
    const ctx = createTestContext();
    const claimantId = claimantIdFor(ctx);
    const wireMockBaseUrl = process.env.WIREMOCK_BASE_URL ?? 'http://localhost:8080';
    const appBaseUrl = process.env.APP_BASE_URL ?? 'http://localhost:3000';
    const wm = new WireMockHarness(wireMockBaseUrl);

    await wm.stub({
      method: 'GET',
      urlPath: `/claim/${claimantId}`,
      responseStatus: 200,
      responseBody: { claimantId, status: 'AWARDED' },
      testId: ctx.testId,
    });

    const browser = await chromium.launch({
      headless: true,
      args: ['--no-sandbox', '--disable-setuid-sandbox'],
    });

    try {
      const page = await browser.newPage();
      const response = await page.goto(`${appBaseUrl}/ui/claim/${claimantId}`);

      expect(response?.status()).toBe(200);
      expect(await page.locator('#claimant-id').textContent()).toBe(claimantId);
      expect(await page.locator('#status').textContent()).toBe('AWARDED');
    } finally {
      await browser.close();
      await wm.teardownByTestId(ctx.testId);
    }
  });
});
