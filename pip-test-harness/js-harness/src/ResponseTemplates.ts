/**
 * Pre-built response body factories for common WireMock stub scenarios.
 */
export const ResponseTemplates = {
  ok(data: Record<string, unknown> = {}): Record<string, unknown> {
    return { ...data };
  },

  notFound(message = 'Not found'): Record<string, unknown> {
    return { error: 'NOT_FOUND', message };
  },

  serverError(message = 'Internal server error'): Record<string, unknown> {
    return { error: 'INTERNAL_SERVER_ERROR', message };
  },
};
