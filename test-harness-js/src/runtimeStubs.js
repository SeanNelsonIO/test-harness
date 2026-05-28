import { validateStub } from './schemaValidator.js';

export class RuntimeStubs {
  constructor(harness, persona) {
    this.harness = harness;
    this.persona = persona;
  }

  citizenApi(id) {
    const method = 'GET';
    const path = `/citizen/${id}`;
    return {
      returns: async (status) => {
        const mapping = {
          request: { method, urlPath: path },
          response: {
            status,
            body: JSON.stringify({ persona: this.persona, status }),
            headers: { 'Content-Type': 'application/json' },
          },
        };
        await validateStub(mapping);
        await this.harness.postMapping(mapping);
        console.log(`[harness] runtime stub registered: ${method} ${path} -> ${status} (persona=${this.persona})`);
      },
    };
  }
}
