import { chromium } from '@playwright/test';
import { createTestContext, WireMockHarness, ResponseTemplates } from '@pip/js-harness';

describe('Playwright UI Test — GET /ui/claim/:claimantId', () => {
  test('Test 3 (Playwright): page renders claimant data from stub', async () => {
    const ctx = createTestContext();
    const wireMockBaseUrl = process.env.WIREMOCK_BASE_URL ?? 'http://localhost:8080';
    const appBaseUrl = process.env.APP_BASE_URL ?? 'http://localhost:3000';
    const wm = new WireMockHarness(wireMockBaseUrl);

    await wm.stub({
      method: 'GET',
      urlPath: `/claim/${ctx.claimantId}`,
      responseStatus: 200,
      responseBody: ResponseTemplates.ok({
        claimantId: ctx.claimantId,
        status: 'AWARDED',
      }),
      testId: ctx.testId,
    });

    const browser = await chromium.launch({
      headless: true,
      args: ['--no-sandbox', '--disable-setuid-sandbox'],
    });

    try {
      const page = await browser.newPage();
      const response = await page.goto(
        `${appBaseUrl}/ui/claim/${ctx.claimantId}`,
      );

      expect(response?.status()).toBe(200);

      const claimantIdEl = await page.locator('#claimant-id').textContent();
      expect(claimantIdEl).toBe(ctx.claimantId);

      const statusEl = await page.locator('#status').textContent();
      expect(statusEl).toBe('AWARDED');
    } finally {
      await browser.close();
      await wm.teardownByTestId(ctx.testId);
    }
  });
});
