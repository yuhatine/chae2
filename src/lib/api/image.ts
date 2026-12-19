const IMAGE_PROXY_PATH = /^\/cdn-img\/proxy\/[A-Za-z0-9_-]{43}$/

/**
 * Resolves an API-provided image path to the same-origin image gateway.
 * The browser only requests Chae's own route; the server forwards to the
 * configured comic API. Absolute URLs, CDN hosts, and arbitrary paths are
 * rejected so the browser can never be pointed elsewhere.
 */
export function resolveImageUrl(path: string | null | undefined): string | null {
  if (!path) return null
  if (!IMAGE_PROXY_PATH.test(path)) return null
  return path
}

export function isImageProxyPath(path: string | null | undefined): boolean {
  return typeof path === 'string' && IMAGE_PROXY_PATH.test(path)
}
