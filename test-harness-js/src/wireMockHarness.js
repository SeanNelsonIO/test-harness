import { resolve } from 'path';

export class WireMockHarness {
  constructor({ personaBase } = {}) {
    this.personaBase = resolve(personaBase || './personas');
    this.started = false;
    this.persona = null;
  }

  async start() {
    this.started = true;
    console.log(`[harness] starting WireMock stub runtime from ${this.personaBase}`);
    return this;
  }

  async usePersona(personaTag) {
    if (!this.started) {
      throw new Error('Harness must be started before loading a persona');
    }
    this.persona = personaTag;
    console.log(`[harness] persona loaded: ${personaTag}`);
  }
}
