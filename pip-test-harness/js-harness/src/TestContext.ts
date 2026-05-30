import { v4 as uuidv4 } from 'uuid';

export interface TestContext {
  readonly testId: string;
  readonly claimantId: string;
  readonly nino: string;
  readonly correlationId: string;
  toHeaderMap(): Record<string, string>;
}

function generateNino(): string {
  // Valid NINO: 2 letters + 6 digits + suffix A-D
  // Position 1: exclude D, F, I, Q, U, V
  // Position 2: exclude D, F, I, O, Q, U, V
  const p1Pool = 'ACEGHJKLMNPRSTWXY';
  const p2Pool = 'ACEGHJKLMNPRSTWXY';
  const suffixes = ['A', 'B', 'C', 'D'];

  const c1 = p1Pool[Math.floor(Math.random() * p1Pool.length)];
  const c2 = p2Pool[Math.floor(Math.random() * p2Pool.length)];
  const digits = String(100000 + Math.floor(Math.random() * 900000));
  const suffix = suffixes[Math.floor(Math.random() * suffixes.length)];

  return `${c1}${c2}${digits}${suffix}`;
}

export function createTestContext(): TestContext {
  const testId = uuidv4();
  const shortId = uuidv4().replace(/-/g, '').substring(0, 8);
  const claimantId = `CLM-${shortId}`;
  const nino = generateNino();
  const correlationId = uuidv4();

  return {
    testId,
    claimantId,
    nino,
    correlationId,
    toHeaderMap() {
      return {
        'X-Test-Id': testId,
        'X-Claimant-Id': claimantId,
        'X-Correlation-Id': correlationId,
      };
    },
  };
}
