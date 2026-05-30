import axios from 'axios';
import fs from 'fs';
import path from 'path';

export interface StubOptions {
  method: 'GET' | 'POST' | 'PUT' | 'DELETE' | 'PATCH';
  urlPath: string;
  responseStatus: number;
  responseBody: object | string;
  testId?: string;
}

interface WireMockMapping {
  id: string;
  metadata?: Record<string, unknown>;
}

interface WireMockMappingsResponse {
  mappings: WireMockMapping[];
}

/**
 * Wraps the WireMock admin HTTP API for stub management in Node.js tests.
 */
export class WireMockHarness {
  private readonly baseUrl: string;

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl.endsWith('/') ? baseUrl.slice(0, -1) : baseUrl;
  }

  /**
   * Register a WireMock stub programmatically.
   *
   * @example
   * await wm.stub({ method: 'GET', urlPath: '/claim/CLM-abc', responseStatus: 200,
   *                 responseBody: { status: 'AWARDED' }, testId: ctx.testId });
   */
  async stub(options: StubOptions): Promise<void> {
    const bodyStr =
      typeof options.responseBody === 'string'
        ? options.responseBody
        : JSON.stringify(options.responseBody);

    const mapping: Record<string, unknown> = {
      request: { method: options.method, urlPath: options.urlPath },
      response: {
        status: options.responseStatus,
        body: bodyStr,
        headers: { 'Content-Type': 'application/json' },
      },
    };

    if (options.testId) {
      mapping['metadata'] = { testId: options.testId };
    }

    await axios.post(`${this.baseUrl}/__admin/mappings`, mapping);
  }

  /**
   * Register a stub from a JSON file. Placeholders using {@code {{key}}} syntax
   * are replaced with values from the {@code vars} map.
   * The testId is automatically injected into stub metadata for teardown.
   *
   * @param filePath  Absolute path to the stub JSON file
   * @param testId    The current test's unique ID
   * @param vars      Placeholder values, e.g. `{ claimantId: 'CLM-abc123' }`
   *
   * @example
   * await wm.stubFromFile(
   *   path.join(__dirname, '__stubs__/get-claim-awarded.json'),
   *   ctx.testId,
   *   { claimantId }
   * );
   */
  async stubFromFile(
    filePath: string,
    testId: string,
    vars: Record<string, string> = {},
  ): Promise<void> {
    let template = fs.readFileSync(filePath, 'utf-8');

    template = template.replace(/\{\{testId\}\}/g, testId);
    for (const [key, value] of Object.entries(vars)) {
      template = template.replace(new RegExp(`\\{\\{${key}\\}\\}`, 'g'), value);
    }

    const mapping = JSON.parse(template) as Record<string, unknown>;
    mapping['metadata'] = { testId };

    await axios.post(`${this.baseUrl}/__admin/mappings`, mapping);
  }

  /**
   * Remove all stubs tagged with the given testId. Idempotent.
   */
  async teardownByTestId(testId: string): Promise<void> {
    try {
      const resp = await axios.get<WireMockMappingsResponse>(
        `${this.baseUrl}/__admin/mappings`,
      );
      const toDelete = resp.data.mappings.filter(
        (m) => m.metadata?.['testId'] === testId,
      );
      await Promise.all(
        toDelete.map((m) =>
          axios
            .delete(`${this.baseUrl}/__admin/mappings/${m.id}`)
            .catch(() => undefined),
        ),
      );
    } catch {
      // Idempotent — if WireMock is unavailable, teardown is a no-op
    }
  }
}
