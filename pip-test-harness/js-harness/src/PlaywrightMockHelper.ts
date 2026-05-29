import type { Page, Route } from '@playwright/test';
import type { TestContext } from './TestContext';

/**
 * Helper for intercepting network requests in Playwright tests.
 * Use when testing pure UI behaviour without a running WireMock instance.
 */
export class PlaywrightMockHelper {
  /**
   * Intercept requests matching the given URL pattern and fulfill with a mock response.
   */
  static async mockRoute(
    page: Page,
    urlPattern: string | RegExp,
    status: number,
    body: Record<string, unknown>,
  ): Promise<void> {
    await page.route(urlPattern, (route: Route) => {
      void route.fulfill({
        status,
        contentType: 'application/json',
        body: JSON.stringify(body),
      });
    });
  }

  /**
   * Intercept requests and add TestContext headers to the mock response.
   */
  static async mockRouteFromContext(
    page: Page,
    urlPattern: string | RegExp,
    ctx: TestContext,
    status: number,
    body: Record<string, unknown>,
  ): Promise<void> {
    await page.route(urlPattern, (route: Route) => {
      void route.fulfill({
        status,
        contentType: 'application/json',
        body: JSON.stringify(body),
        headers: ctx.toHeaderMap(),
      });
    });
  }
}
