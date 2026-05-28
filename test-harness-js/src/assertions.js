import { Kafka } from 'kafkajs';
import { PersistenceStore } from './persistenceStore.js';

const defaultBrokers = (process.env.KAFKA_BOOTSTRAP_SERVERS || 'localhost:9092').split(',');

export class AwaitAssertions {
  constructor({ brokers = defaultBrokers, persistenceDb = './harness-store.db' } = {}) {
    this.kafka = new Kafka({ brokers });
    this.persistenceStore = new PersistenceStore(persistenceDb);
  }

  async consumed(topic, id) {
    const consumer = this.kafka.consumer({ groupId: `assertion-${Date.now()}-${Math.random()}` });
    await consumer.connect();
    await consumer.subscribe({ topic, fromBeginning: true });

    const timeoutAt = Date.now() + 15000;

    try {
      await Promise.race([
        consumer.run({
          eachMessage: async ({ message }) => {
            const key = message.key?.toString();
            if (key === id) {
              console.log(`[harness] consumed event on topic=${topic} id=${id}`);
              await consumer.stop();
            }
          },
        }),
        new Promise((_, reject) => setTimeout(() => reject(new Error(`Timed out waiting for consumed event ${topic} id=${id}`)), 15000)),
      ]);
    } finally {
      await consumer.disconnect();
    }
  }

  async persisted(table, id) {
    if (!(await this.persistenceStore.awaitRecord(table, id, 15000))) {
      throw new Error(`Timed out waiting for persisted record ${table} id=${id}`);
    }
    console.log(`[harness] persisted record found table=${table} id=${id}`);
  }
}
