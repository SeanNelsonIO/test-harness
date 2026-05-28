export class RuntimeStubs {
  constructor(persona) {
    this.persona = persona;
  }

  citizenApi(id) {
    return {
      returns: (status) => {
        console.log(`[harness] runtime stub: GET /citizen/${id} -> ${status} (persona=${this.persona})`);
      }
    };
  }
}
