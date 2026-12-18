const IMAGE_PROXY_PATH = /^\/cdn-img\/proxy\/[A-Za-z0-9_-]{43}$/

export function apiOrigin(): string {
  const raw = process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://127.0.0.1:8080'
  return raw.replace(/\/+$/, '')
}

/**
 * Resolves an API-provided image path against the configured API origin.
 * Only the API image proxy route is accepted. Absolute URLs, CDN hosts, and
 * arbitrary paths are rejected so the browser can never be pointed elsewhere.
 */
export function resolveImageUrl(path: string | null | undefined): string | null {
  if (!path) return null
  if (!IMAGE_PROXY_PATH.test(path)) return null
  return `${apiOrigin()}${path}`
}

export function isImageProxyPath(path: string | null | undefined): boolean {
  return typeof path === 'string' && IMAGE_PROXY_PATH.test(path)
}
