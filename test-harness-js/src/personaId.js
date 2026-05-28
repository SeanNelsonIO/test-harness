import { randomUUID } from 'crypto';

export function personaId(persona) {
  const suffix = randomUUID().slice(0, 8);
  return `${persona}_${suffix}`;
}
