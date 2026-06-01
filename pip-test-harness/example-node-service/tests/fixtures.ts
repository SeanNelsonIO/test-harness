import { TestContext } from '@pip/js-harness';

/**
 * Service-local fixture helpers for the claims domain.
 * Lives in the service repo — not the shared harness — because claimantId is specific to this domain.
 */

/** Derives a stable claimantId from the test's unique testId. */
export function claimantIdFor(ctx: TestContext): string {
  return `CLM-${ctx.testId.replace(/-/g, '').substring(0, 8)}`;
}

/** Minimal claim request body for POST /claim. */
export function claimRequestBody(claimantId: string): object {
  return { claimantId };
}
