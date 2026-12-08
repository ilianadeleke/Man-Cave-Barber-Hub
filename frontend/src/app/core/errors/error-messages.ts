/**
 * Which message (i18n key in en.json / fr.json) to show for each error code.
 *
 * Adding a code for your feature (for example SLOT_TAKEN from appointments-service):
 *   1. throw it from the backend: new ConflictException("SLOT_TAKEN", "...")
 *   2. add it here: SLOT_TAKEN: 'errors.slotTaken'
 *   3. add errors.slotTaken to BOTH en.json and fr.json. Say what happened AND what to do next.
 */
const MESSAGE_KEYS: Record<string, string> = {
  NETWORK: 'errors.network',
  UNAUTHENTICATED: 'errors.sessionExpired',
  FORBIDDEN: 'errors.forbidden',
  NOT_FOUND: 'errors.notFound',
  CONFLICT: 'errors.conflict',
  INVALID_INPUT: 'errors.invalidInput',
  VALIDATION_FAILED: 'errors.validationFailed',
  MALFORMED_REQUEST: 'errors.invalidInput',
  METHOD_NOT_ALLOWED: 'errors.unexpected',
  TOO_MANY_REQUESTS: 'errors.tooManyRequests',
  UNAVAILABLE: 'errors.unavailable',
  UNEXPECTED: 'errors.unexpected',
};

/** Message for a code; an unknown code falls back to a message based on the HTTP status. */
export function messageKeyFor(code: string, status: number): string {
  return MESSAGE_KEYS[code] ?? fallbackForStatus(status);
}

function fallbackForStatus(status: number): string {
  if (status === 0) return MESSAGE_KEYS['NETWORK'];
  if (status === 401) return MESSAGE_KEYS['UNAUTHENTICATED'];
  if (status === 403) return MESSAGE_KEYS['FORBIDDEN'];
  if (status === 404) return MESSAGE_KEYS['NOT_FOUND'];
  if (status === 409) return MESSAGE_KEYS['CONFLICT'];
  if (status >= 400 && status < 500) return MESSAGE_KEYS['INVALID_INPUT'];
  if (status === 502 || status === 503 || status === 504) return MESSAGE_KEYS['UNAVAILABLE'];
  return MESSAGE_KEYS['UNEXPECTED'];
}
