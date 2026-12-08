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
