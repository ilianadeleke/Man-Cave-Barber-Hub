// Sets the production Auth0 settings before the build
import { writeFileSync } from 'node:fs';

const { AUTH0_ISSUER_URI, AUTH0_AUDIENCE, AUTH0_SPA_CLIENT_ID } = process.env;
const missing = Object.entries({ AUTH0_ISSUER_URI, AUTH0_AUDIENCE, AUTH0_SPA_CLIENT_ID })
  .filter(([, value]) => !value)
  .map(([name]) => name);
if (missing.length > 0) {
  console.error(`Missing build arguments: ${missing.join(', ')}`);
  process.exit(1);
}

const environment = {
  production: true,
  apiUrl: '/api/v1',
  auth0: {
    domain: new URL(AUTH0_ISSUER_URI).host,
    clientId: AUTH0_SPA_CLIENT_ID,
    audience: AUTH0_AUDIENCE,
    connection: 'Username-Password-Authentication',
  },
};

writeFileSync(
  new URL('../src/environments/environment.ts', import.meta.url),
  `export const environment = ${JSON.stringify(environment, null, 2)};\n`,
);
console.log(`Production build for the Auth0 tenant ${environment.auth0.domain}`);
