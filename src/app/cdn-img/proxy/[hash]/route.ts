import { NextResponse } from 'next/server'
import { serverApiBase } from '@/lib/api/server'

const HASH_PATTERN = /^[A-Za-z0-9_-]{43}$/

function jsonError(status: number, code: string, message: string): Response {
  return NextResponse.json(
    { ok: false, error: { code, message } },
    { status, headers: { 'cache-control': 'no-store' } }
  )
}

/**
 * Same-origin image gateway. The browser only ever requests Chae's own
 * /cdn-img/proxy/{hash} path; the server streams the bytes from the configured
 * comic API image proxy. The upstream CDN is never contacted by this app and
 * no CDN host is revealed in headers or bodies.
 */
export async function GET(
  request: Request,
  context: { params: Promise<{ hash: string }> }
): Promise<Response> {
  const { hash } = await context.params
  if (!HASH_PATTERN.test(hash)) {
    return jsonError(400, 'invalid_image_reference', 'The image reference is invalid.')
  }

  const headers = new Headers({ accept: 'image/*' })
  const ifNoneMatch = request.headers.get('if-none-match')
  const ifModifiedSince = request.headers.get('if-modified-since')
  if (ifNoneMatch) headers.set('if-none-match', ifNoneMatch)
  if (ifModifiedSince) headers.set('if-modified-since', ifModifiedSince)

  let upstream: Response
  try {
    upstream = await fetch(`${serverApiBase()}/cdn-img/proxy/${hash}`, {
      headers,
      signal: AbortSignal.timeout(30_000),
      cache: 'no-store'
    })
  } catch {
    return jsonError(502, 'image_fetch_failed', 'The image could not be loaded.')
  }

  if (upstream.status === 304) {
    const responseHeaders = new Headers({ 'cache-control': 'public, max-age=86400' })
    for (const name of ['etag', 'last-modified']) {
      const value = upstream.headers.get(name)
      if (value) responseHeaders.set(name, value)
    }
    return new Response(null, { status: 304, headers: responseHeaders })
  }

  if (!upstream.ok) {
    if (upstream.status === 404) {
      return jsonError(404, 'not_found', 'The requested image was not found.')
    }
    if (upstream.status === 429) {
      const retryAfter = upstream.headers.get('retry-after')
      const response = jsonError(429, 'rate_limited', 'Too many requests. Try again later.')
      if (retryAfter) response.headers.set('retry-after', retryAfter)
      return response
    }
    return jsonError(502, 'image_fetch_failed', 'The image could not be loaded.')
  }

  const contentType = upstream.headers.get('content-type') ?? ''
  if (!contentType.toLowerCase().startsWith('image/')) {
    return jsonError(
      502,
      'invalid_image_content',
      'The upstream response is not a supported image.'
    )
  }

  const responseHeaders = new Headers({
    'content-type': contentType,
    'cache-control': 'public, max-age=86400',
    'x-content-type-options': 'nosniff'
  })
  for (const name of ['etag', 'last-modified']) {
    const value = upstream.headers.get(name)
    if (value) responseHeaders.set(name, value)
  }

  return new Response(upstream.body, { status: 200, headers: responseHeaders })
}
