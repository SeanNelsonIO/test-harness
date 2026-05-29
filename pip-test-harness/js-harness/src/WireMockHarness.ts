import axios from 'axios';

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
   * Register a WireMock stub. Optionally tags the stub with a testId for later teardown.
   */
  async stub(options: StubOptions): Promise<void> {
    const bodyStr =
      typeof options.responseBody === 'string'
        ? options.responseBody
        : JSON.stringify(options.responseBody);

    const mapping: Record<string, unknown> = {
      request: {
        method: options.method,
        urlPath: options.urlPath,
      },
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
            .catch(() => {
              // Idempotent — ignore 404 from race conditions
            }),
        ),
      );
    } catch {
      // Idempotent — if WireMock is unavailable, teardown is a no-op
    }
  }
}
