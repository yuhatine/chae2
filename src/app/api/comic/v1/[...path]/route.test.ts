import { beforeEach, describe, expect, it, vi } from 'vitest'
import { GET } from '@/app/api/comic/v1/[...path]/route'

const fetchMock = vi.fn()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockResolvedValue(
    new Response(JSON.stringify({ ok: true, data: {} }), {
      headers: { 'content-type': 'application/json' }
    })
  )
})

function call(path: string[]) {
  return GET(new Request(`http://localhost:3000/api/comic/v1/${path.join('/')}`), {
    params: Promise.resolve({ path })
  })
}

describe('comic API proxy route', () => {
  it('forwards known API routes to the configured origin', async () => {
    const response = await call(['home'])
    expect(response.status).toBe(200)
    expect(fetchMock).toHaveBeenCalledTimes(1)
    const target = fetchMock.mock.calls[0]?.[0] as string
    expect(target.endsWith('/v1/home')).toBe(true)
    expect(fetchMock.mock.calls[0]?.[1]?.headers).toMatchObject({ accept: 'application/json' })
  })

  it('rejects unknown routes instead of acting as an open proxy', async () => {
    const blocked = [
      ['admin'],
      ['v1', 'home'],
      ['series', '..', 'home'],
      ['series', 'not-a-uuid', 'similar'],
      ['chapters', 'not-a-uuid'],
      ['series', '11111111-1111-1111-1111-111111111111', 'unknown']
    ]
    for (const path of blocked) {
      const response = await call(path)
      expect(response.status).toBe(404)
    }
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('drops non-contract query parameters before forwarding', async () => {
    const request = new Request(
      'http://localhost:3000/api/comic/v1/series?limit=10&q=solo&evil=1&sort=latest'
    )
    await GET(request, { params: Promise.resolve({ path: ['series'] }) })
    const target = fetchMock.mock.calls[0]?.[0] as string
    expect(target).toContain('q=solo')
    expect(target).toContain('limit=10')
    expect(target).toContain('sort=latest')
    expect(target).not.toContain('evil=')
  })

  it('returns a safe JSON error when the API is unreachable', async () => {
    fetchMock.mockRejectedValue(new Error('ECONNREFUSED secret-host'))
    const response = await call(['home'])
    expect(response.status).toBe(502)
    const body = await response.json()
    expect(body).toEqual({
      ok: false,
      error: { code: 'network_error', message: 'The comic API is unavailable.' }
    })
    expect(JSON.stringify(body)).not.toContain('secret-host')
  })
})
