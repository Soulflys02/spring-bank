import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
  input: '../backend/openapi.json',
  output: 'src/app/api',
  plugins: ['@hey-api/typescript', { name: 'zod', requests: false, responses: false }],
});
