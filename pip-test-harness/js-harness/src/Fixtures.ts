import { v4 as uuidv4 } from 'uuid';
import type { TestContext } from './TestContext';

export interface Claimant {
  id: string;
  claimantId: string;
  nino: string;
  firstName: string;
  lastName: string;
  dateOfBirth: string;
  mobilityScore: number;
  dailyLivingScore: number;
  testId?: string;
}

export interface Claim {
  id: string;
  claimantId: string;
  status: 'SUBMITTED' | 'UNDER_ASSESSMENT' | 'AWARDED' | 'REJECTED';
  submittedAt: string;
  testId?: string;
}

export function buildClaimant(overrides: Partial<Claimant> = {}): Claimant {
  return {
    id: uuidv4(),
    claimantId: `CLM-${uuidv4().replace(/-/g, '').substring(0, 8)}`,
    nino: 'AB123456C',
    firstName: 'Jane',
    lastName: 'Doe',
    dateOfBirth: '1985-06-15',
    mobilityScore: 8,
    dailyLivingScore: 10,
    ...overrides,
  };
}

export function buildClaim(overrides: Partial<Claim> = {}): Claim {
  return {
    id: uuidv4(),
    claimantId: `CLM-${uuidv4().replace(/-/g, '').substring(0, 8)}`,
    status: 'SUBMITTED',
    submittedAt: new Date().toISOString(),
    ...overrides,
  };
}

export function buildClaimantFromContext(
  ctx: TestContext,
  overrides: Partial<Claimant> = {},
): Claimant {
  return buildClaimant({
    claimantId: ctx.claimantId,
    nino: ctx.nino,
    testId: ctx.testId,
    ...overrides,
  });
}
