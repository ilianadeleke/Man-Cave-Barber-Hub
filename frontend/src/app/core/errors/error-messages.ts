export function messageKeyFor(status: number): string {
  if (status === 0) return 'errors.network';
  if (status === 401) return 'errors.sessionExpired';
  if (status === 403) return 'errors.forbidden';
  if (status === 404) return 'errors.notFound';
  if (status === 409) return 'errors.conflict';
  if (status === 429) return 'errors.tooManyRequests';
  if (status >= 400 && status < 500) return 'errors.invalidInput';
  if (status === 502 || status === 503 || status === 504) return 'errors.unavailable';
  return 'errors.unexpected';
}
