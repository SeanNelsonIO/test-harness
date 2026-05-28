import { GenericContainer } from 'testcontainers';
import { resolve } from 'path';
import { existsSync } from 'fs';
import fetch from 'node-fetch';

export class WireMockHarness {
  constructor({ personaBase = './personas', wireMockImage = 'wiremock/wiremock:2.35.0' } = {}) {
    this.personaBase = resolve(personaBase);
    this.wireMockImage = wireMockImage;
    this.container = null;
    this.persona = null;
  }

  async usePersona(personaTag) {
    this.persona = personaTag;
    if (this.container) {
      await this.stop();
    }
    await this.start();
  }

  async start() {
    if (!this.persona) {
      throw new Error('Persona must be selected before starting the WireMock harness');
    }

    const personaPath = resolve(this.personaBase, this.persona);
    if (!existsSync(personaPath)) {
      throw new Error(`Persona path not found: ${personaPath}`);
    }

    this.container = await new GenericContainer(this.wireMockImage)
      .withExposedPorts(8080)
      .withBindMount(`${personaPath}/__files`, '/home/wiremock/__files')
      .withBindMount(`${personaPath}/mappings`, '/home/wiremock/mappings')
      .start();

    this.host = this.container.getHost();
    this.port = this.container.getMappedPort(8080);
    this.baseUrl = `http://${this.host}:${this.port}`;
    this.adminUrl = `${this.baseUrl}/__admin`;
    console.log(`[harness] WireMock started at ${this.baseUrl}`);
  }

  async postMapping(mapping) {
    const response = await fetch(`${this.adminUrl}/mappings`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(mapping),
    });
    if (!response.ok) {
      const text = await response.text();
      throw new Error(`WireMock mapping registration failed: ${response.status} ${text}`);
    }
  }

  async stop() {
    if (this.container) {
      await this.container.stop();
      this.container = null;
    }
  }
}
