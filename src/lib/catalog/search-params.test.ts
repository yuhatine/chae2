import { describe, expect, it } from 'vitest'
import { catalogPageHref, parseCatalogSearch } from './search-params'
import { dedupeSeries } from './series'

describe('parseCatalogSearch', () => {
  it('accepts valid catalog filters with defaults', () => {
    const { params, invalid } = parseCatalogSearch({ q: 'solo', page: '2', genre: 'action' })
    expect(invalid).toBe(false)
    expect(params).toEqual({ q: 'solo', page: 2, genre: 'action' })
  })

  it('rejects invalid numeric values and sort directions', () => {
    expect(parseCatalogSearch({ page: 'abc' }).invalid).toBe(true)
    expect(parseCatalogSearch({ min_chapters: '0' }).invalid).toBe(true)
    expect(parseCatalogSearch({ sort_order: 'sideways' }).invalid).toBe(true)
    expect(parseCatalogSearch({ limit: '999' }).invalid).toBe(true)
  })

  it('rejects repeated query parameters instead of guessing', () => {
    expect(parseCatalogSearch({ genre: ['action', 'fantasy'] }).invalid).toBe(true)
  })
})

describe('catalogPageHref', () => {
  it('keeps active filters and toggles only the page', () => {
    expect(catalogPageHref({ q: 'solo', genre: 'action', page: 1 }, 2)).toBe(
      '/search?q=solo&genre=action&page=2'
    )
    expect(catalogPageHref({ q: 'solo', page: 3 }, 1)).toBe('/search?q=solo')
  })
})

describe('dedupeSeries', () => {
  it('removes duplicate ids while preserving order', () => {
    const items = [
      { id: 'a', title: 'One' },
      { id: 'b', title: 'Two' },
      { id: 'a', title: 'One again' }
    ] as Parameters<typeof dedupeSeries>[0]
    expect(dedupeSeries(items).map((item) => item.id)).toEqual(['a', 'b'])
  })
})
