import { describe, expect, it, vi } from 'vitest'
import { createEndpoints, REVALIDATE } from './endpoints'
import type { ApiResult } from './errors'
import type { FetchJson, QueryValue, TransportOptions } from './transport'

interface RecordedCall {
  path: string
  query?: Record<string, QueryValue>
  options?: TransportOptions
}

function endpointsWith(fixtures: Record<string, unknown>) {
  const calls: RecordedCall[] = []
  const fetchJson: FetchJson = vi.fn(async (path, query, options): Promise<ApiResult<unknown>> => {
    calls.push({ path, query, options })
    const fixture = fixtures[path]
    if (fixture === undefined) {
      return { ok: false, error: { kind: 'not_found', code: 'not_found', status: 404 } }
    }
    return { ok: true, data: fixture }
  })
  return { api: createEndpoints(fetchJson), calls }
}

const seriesListFixture = {
  filters: { sort: 'latest', sortOrder: 'desc' },
  pagination: { page: 1, offset: 0, limit: 24, count: 1, hasNext: true },
  items: [{ id: 'b99d0037-0dae-4022-a1c6-dee6327598f5', title: 'Example' }]
}

const chapterListFixture = {
  mangaId: '11111111-1111-1111-1111-111111111111',
  sortOrder: 'desc',
  count: 2,
  hasNext: true,
  nextCursor: 'eyJzIjo3LCJpIjoxNjI1Mjl9',
  truncated: false,
  items: [
    { id: '97d6e8e9-fc28-44df-a80d-b353c1a5901e', number: 8, url: '/chapters/x' },
    { id: 'ef7707b6-4850-4104-a8ac-5f131b93d024', number: 7, url: '/chapters/y' }
  ]
}

describe('typed endpoints against the real contract', () => {
  it('requests the home aggregation with the API limit parameter', async () => {
    const { api, calls } = endpointsWith({
      '/home': { hero: [], recommendations: [], popularDaily: [], projects: [], latestUpdates: [] }
    })
    const result = await api.home(8)
    expect(result.ok).toBe(true)
    expect(calls[0]).toMatchObject({
      path: '/home',
      query: { limit: 8 },
      options: { revalidateSeconds: REVALIDATE.home }
    })
  })

  it('serializes catalog filters with upstream parameter names', async () => {
    const { api, calls } = endpointsWith({ '/series': seriesListFixture })
    const result = await api.seriesList({
      q: 'solo',
      status: 'ongoing',
      genre: 'action',
      minChapters: 50,
      sort: 'popularity',
      sortOrder: 'desc',
      page: 3,
      limit: 30
    })
    expect(result.ok).toBe(true)
    expect(calls[0]?.query).toEqual({
      q: 'solo',
      status: 'ongoing',
      genre: 'action',
      min_chapters: 50,
      sort: 'popularity',
      sort_order: 'desc',
      page: 3,
      limit: 30
    })
  })

  it('sends popular period and cursor through the real parameter names', async () => {
    const { api, calls } = endpointsWith({
      '/series/popular': {
        period: 'all_time',
        pagination: { limit: 24, count: 1, hasNext: true },
        items: []
      }
    })
    const result = await api.popular('all_time', 'eyJzIjo3', 24)
    expect(result.ok).toBe(true)
    expect(calls[0]?.query).toEqual({ period: 'all_time', cursor: 'eyJzIjo3', limit: 24 })
  })

  it('requests chapters with sort_order and all flags', async () => {
    const { api, calls } = endpointsWith({
      '/series/11111111-1111-1111-1111-111111111111/chapters': chapterListFixture
    })
    const result = await api.chapters('11111111-1111-1111-1111-111111111111', {
      limit: 30,
      sortOrder: 'asc',
      all: true
    })
    expect(result.ok).toBe(true)
    expect(calls[0]?.query).toEqual({ limit: 30, sort_order: 'asc', all: 'true' })
  })

  it('requests taxonomy listings with type in the path', async () => {
    const { api, calls } = endpointsWith({
      '/taxonomies/genre': {
        type: 'genre',
        count: 1,
        hasNext: false,
        items: [{ name: 'Action', slug: 'action' }]
      }
    })
    const result = await api.taxonomies('genre', 50, 20)
    expect(result.ok).toBe(true)
    expect(calls[0]).toMatchObject({
      path: '/taxonomies/genre',
      query: { limit: 50, offset: 20 }
    })
  })

  it('passes cursors and limits to reviews and chapter detail', async () => {
    const { api, calls } = endpointsWith({
      '/series/11111111-1111-1111-1111-111111111111/reviews': {
        mangaId: '11111111-1111-1111-1111-111111111111',
        pagination: { limit: 10, count: 1, hasNext: true, nextCursor: 'abc' },
        items: [{ id: 'r1', text: 'good', isSpoiler: false, score: 9 }]
      },
      '/chapters/33333333-3333-3333-3333-333333333333': {
        id: '33333333-3333-3333-3333-333333333333',
        url: '/chapters/x',
        pageCount: 2,
        images: [
          { page: 1, url: '/cdn-img/proxy/' + 'A'.repeat(43) },
          { page: 2, url: '/cdn-img/proxy/' + 'B'.repeat(43) }
        ]
      }
    })
    const reviews = await api.reviews('11111111-1111-1111-1111-111111111111', 'abc', 10)
    expect(reviews.ok).toBe(true)
    expect(calls[0]?.query).toEqual({ cursor: 'abc', limit: 10 })

    const chapter = await api.chapter('33333333-3333-3333-3333-333333333333')
    expect(chapter.ok).toBe(true)
    if (chapter.ok) expect(chapter.data.images).toHaveLength(2)
  })

  it('normalizes empty home data to empty arrays', async () => {
    const { api } = endpointsWith({ '/home': {} })
    const result = await api.home()
    expect(result.ok).toBe(true)
    if (result.ok) {
      expect(result.data.hero).toEqual([])
      expect(result.data.latestUpdates).toEqual([])
    }
  })

  it('reports schema drift as a parse error instead of passing data through', async () => {
    const { api } = endpointsWith({ '/home': { hero: 'not-an-array' } })
    const result = await api.home()
    expect(result.ok).toBe(false)
    if (!result.ok) expect(result.error.kind).toBe('parse')
  })

  it('propagates API errors untouched', async () => {
    const { api } = endpointsWith({})
    const result = await api.detail('11111111-1111-1111-1111-111111111111')
    expect(result.ok).toBe(false)
    if (!result.ok) expect(result.error.kind).toBe('not_found')
  })

  it('forwards cancellation signals', async () => {
    const { api, calls } = endpointsWith({ '/home': {} })
    const controller = new AbortController()
    await api.home(5, { signal: controller.signal })
    expect(calls[0]?.options?.signal).toBe(controller.signal)
  })

  it('rejects invalid taxonomy types before any request', async () => {
    const { api, calls } = endpointsWith({})
    const result = await api.taxonomies('planet' as never)
    expect(result.ok).toBe(false)
    if (!result.ok) expect(result.error.kind).toBe('invalid')
    expect(calls).toHaveLength(0)
  })
})
