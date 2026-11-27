/** URL base da API, definida em runtime pelo /config.js servido pelo Nginx. */
export function apiBase(): string {
  const url = (window as unknown as { APRO_API_URL?: string }).APRO_API_URL;
  const root = url && url.trim() ? url.replace(/\/$/, '') : '';
  return `${root}/api`;
}
