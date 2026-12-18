import { NextResponse } from 'next/server'
import { networkError } from '@/lib/api/transport'
import { serverApiBase } from '@/lib/api/server'

const UUID = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'
const SLUG = '[a-z0-9][a-z0-9-]{0,127}'
const TAXONOMY = '(?:genre|theme|format|subformat|author|artist)'
const LIST_PARAMS = new Set([
  'q',
  'type',
  'status',
  'format',
  'subformat',
  'genre',
  'theme',
  'author',
  'artist',
  'min_chapters',
  'sort',
  'sort_order',
  'page',
  'offset',
  'limit',
  'period',
  'cursor',
  'all'
])

function allowedPath(path: string[]): boolean {
  const joined = path.join('/')
  if (joined === 'home' || joined === 'filters') return true
  if (joined === 'series' || joined === 'series/latest' || joined === 'series/new') return true
  if (joined === 'series/popular') return true
  if (joined === 'series/recommendations/lists') return true
  if (new RegExp(`^series/recommendations/${SLUG}$`).test(joined)) return true
  if (new RegExp(`^taxonomies/${TAXONOMY}$`).test(joined)) return true
  if (new RegExp(`^series/${UUID}(?:/similar|/reviews|/chapters)?$`).test(joined)) return true
  if (new RegExp(`^chapters/${UUID}$`).test(joined)) return true
  return false
}

function filteredQuery(request: Request): string {
  const incoming = new URL(request.url).searchParams
  const params = new URLSearchParams()
  for (const [key, value] of incoming.entries()) {
    if (LIST_PARAMS.has(key) && value.length <= 512) {
      params.set(key, value)
    }
  }
  const serialized = params.toString()
  return serialized ? `?${serialized}` : ''
}

function revalidateFor(path: string[]): number {
  const joined = path.join('/')
  if (joined === 'home') return 60
  if (joined === 'series/popular') return 120
  if (joined.startsWith('series/recommendations/lists')) return 300
  if (joined.startsWith('series/recommendations/')) return 120
  if (joined.startsWith('taxonomies/') || joined === 'filters') return 300
  if (joined.endsWith('/chapters')) return 60
  if (joined.startsWith('chapters/')) return 90
  if (/^series\/[0-9a-fA-F-]{36}/.test(joined)) return 120
  return 45
}

export async function GET(
  request: Request,
  context: { params: Promise<{ path: string[] }> }
): Promise<Response> {
  const { path } = await context.params
  if (!path || path.length === 0 || path.length > 3 || !allowedPath(path)) {
    return NextResponse.json(
      { ok: false, error: { code: 'not_found', message: 'Unknown API route.' } },
      { status: 404 }
    )
  }

  const target = `${serverApiBase()}/v1/${path.join('/')}${filteredQuery(request)}`
  let upstream: Response
  try {
    upstream = await fetch(target, {
      headers: { accept: 'application/json' },
      signal: AbortSignal.timeout(12_000),
      next: { revalidate: revalidateFor(path) }
    })
  } catch {
    return NextResponse.json(
      { ok: false, error: { code: networkError().code, message: 'The comic API is unavailable.' } },
      { status: 502, headers: { 'cache-control': 'no-store' } }
    )
  }

  const response = new Response(upstream.body, {
    status: upstream.status,
    headers: {
      'content-type': upstream.headers.get('content-type') ?? 'application/json',
      'cache-control': 'no-store'
    }
  })

  if (!upstream.ok) {
    // Parse only to normalize malformed error bodies, keeping the API status.
    return response
  }

  // The body already carries the API envelope. Reading it here would defeat
  // streaming, so let the JSON response pass through unchanged.
  return response
}
