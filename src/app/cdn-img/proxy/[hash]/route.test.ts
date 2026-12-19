import { beforeEach, describe, expect, it, vi } from 'vitest'
import { GET } from '@/app/cdn-img/proxy/[hash]/route'

const HASH = 'A'.repeat(43)
const fetchMock = vi.fn()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

function call(hash: string, request = new Request('http://localhost:3000/cdn-img/proxy/x')) {
  return GET(request, { params: Promise.resolve({ hash }) })
}

describe('image gateway route', () => {
  it('rejects malformed hashes without contacting the API', async () => {
    const response = await call('short')
    expect(response.status).toBe(400)
    const body = await response.json()
    expect(body.error.code).toBe('invalid_image_reference')
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('streams image bytes with safe cache headers', async () => {
    fetchMock.mockResolvedValue(
      new Response('jpeg-bytes', {
        status: 200,
        headers: { 'content-type': 'image/jpeg', etag: '"v1"' }
      })
    )
    const response = await call(HASH)
    expect(response.status).toBe(200)
    expect(response.headers.get('content-type')).toBe('image/jpeg')
    expect(response.headers.get('cache-control')).toBe('public, max-age=86400')
    expect(response.headers.get('x-content-type-options')).toBe('nosniff')
    expect(await response.text()).toBe('jpeg-bytes')
    const target = fetchMock.mock.calls[0]?.[0] as string
    expect(target.endsWith(`/cdn-img/proxy/${HASH}`)).toBe(true)
  })

  it('forwards conditional requests and passes 304 through', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 304, headers: { etag: '"v1"' } }))
    const request = new Request('http://localhost:3000/cdn-img/proxy/x', {
      headers: { 'if-none-match': '"v1"' }
    })
    const response = await call(HASH, request)
    expect(response.status).toBe(304)
    const requestHeaders = fetchMock.mock.calls[0]?.[1]?.headers as Headers
    expect(requestHeaders.get('if-none-match')).toBe('"v1"')
  })

  it('rejects non-image content', async () => {
    fetchMock.mockResolvedValue(
      new Response('<html>nope</html>', { status: 200, headers: { 'content-type': 'text/html' } })
    )
    const response = await call(HASH)
    expect(response.status).toBe(502)
    const body = await response.json()
    expect(body.error.code).toBe('invalid_image_content')
  })

  it('maps upstream failures to safe JSON without leaking bodies', async () => {
    fetchMock.mockResolvedValue(
      new Response('{"secret":"upstream"}', {
        status: 500,
        headers: { 'content-type': 'application/json' }
      })
    )
    const response = await call(HASH)
    expect(response.status).toBe(502)
    const body = await response.json()
    expect(body.error.code).toBe('image_fetch_failed')
    expect(JSON.stringify(body)).not.toContain('secret')

    fetchMock.mockResolvedValue(new Response('', { status: 404 }))
    const missing = await call(HASH)
    expect(missing.status).toBe(404)
  })

  it('handles unreachable API without leaking internals', async () => {
    fetchMock.mockRejectedValue(new Error('connect ECONNREFUSED 10.0.0.9:8080'))
    const response = await call(HASH)
    expect(response.status).toBe(502)
    const text = await response.text()
    expect(text).not.toContain('ECONNREFUSED')
    expect(text).not.toContain('10.0.0.9')
  })
})
