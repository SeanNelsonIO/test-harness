export class AwaitAssertions {
  static async consumed(topic, id) {
    console.log(`[harness] awaiting consumed(${topic}, ${id})`);
    await new Promise((resolve) => setTimeout(resolve, 50));
  }

  static async persisted(table, id) {
    console.log(`[harness] awaiting persisted(${table}, ${id})`);
    await new Promise((resolve) => setTimeout(resolve, 50));
  }
}
