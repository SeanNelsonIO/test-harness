import Ajv from 'ajv';
import { readFile } from 'fs/promises';
import { dirname, resolve } from 'path';
import { fileURLToPath } from 'url';

let validateFn;

async function loadValidator() {
  if (validateFn) {
    return validateFn;
  }

  const schemaPath = resolve(dirname(fileURLToPath(import.meta.url)), 'schema', 'runtime-stub-schema.json');
  const schema = JSON.parse(await readFile(schemaPath, 'utf8'));
  validateFn = new Ajv({ allErrors: true }).compile(schema);
  return validateFn;
}

export async function validateStub(stub) {
  const validator = await loadValidator();
  const valid = validator(stub);
  if (!valid) {
    throw new Error(`Runtime stub schema validation failed: ${JSON.stringify(validator.errors, null, 2)}`);
  }
}
