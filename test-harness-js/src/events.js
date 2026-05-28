import { readFile } from 'fs/promises';
import { resolve } from 'path';
import { Kafka } from 'kafkajs';

export class Events {
  constructor({ personaBase = './personas', brokers = (process.env.KAFKA_BOOTSTRAP_SERVERS || 'localhost:9092').split(',') } = {}) {
    this.personaBase = resolve(personaBase);
    this.kafka = new Kafka({ brokers });
    this.producer = this.kafka.producer();
    this.admin = this.kafka.admin();
    this.connected = false;
  }

  async connect() {
    if (!this.connected) {
      await this.producer.connect();
      await this.admin.connect();
      this.connected = true;
    }
  }

  async publish(persona, eventType, id) {
    const eventPath = resolve(this.personaBase, persona, 'events', `${eventType}.json`);
    const payload = JSON.parse(await readFile(eventPath, 'utf8'));
    payload.id = id;

    await this.ensureTopic(eventType);
    await this.producer.send({
      topic: eventType,
      messages: [{ key: id, value: JSON.stringify(payload) }],
    });

    console.log(`[harness] published event ${eventType} for persona=${persona} id=${id}`);
    return payload;
  }

  async ensureTopic(eventType) {
    const topics = await this.admin.listTopics();
    if (!topics.includes(eventType)) {
      await this.admin.createTopics({ topics: [{ topic: eventType, numPartitions: 1, replicationFactor: 1 }] });
    }
  }

  async disconnect() {
    if (this.connected) {
      await this.producer.disconnect();
      await this.admin.disconnect();
      this.connected = false;
    }
  }
}
