// Writes src/environments/environment.ts with the production Auth0 settings, before `ng build`.
// Run by the Dockerfile, only when AUTH0_ISSUER_URI is passed as a build argument (docker-compose.prod.yml).
// Local runs, PR previews and the demo keep the committed file (dev Auth0 tenant).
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
    // The same tenant the gateway checks tokens against, without https:// and the trailing slash.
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
