import { readFile } from 'fs/promises';
import { resolve } from 'path';

export class Events {
  constructor(personaBase = './personas') {
    this.personaBase = resolve(personaBase);
  }

  async publish(persona, eventType, id) {
    const eventPath = resolve(this.personaBase, persona, 'events', `${eventType}.json`);
    const payload = JSON.parse(await readFile(eventPath, 'utf8'));
    payload.id = id;
    console.log(`[harness] publish event ${eventType} for persona=${persona} id=${id}`);
    console.log(JSON.stringify(payload, null, 2));
    return payload;
  }
}
