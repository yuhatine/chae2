import {
  chapterListSchema,
  chapterSchema,
  filterOptionsSchema,
  homeSchema,
  popularListSchema,
  recommendationListSchema,
  recommendationSchema,
  reviewsSchema,
  seriesListSchema,
  seriesSchema,
  similarSeriesSchema,
  taxonomyListSchema,
  type CatalogParams,
  type PopularPeriod,
  type TaxonomyType
} from './contracts'
import type { ApiResult } from './errors'
import type { FetchJson, QueryValue, TransportOptions } from './transport'
import { validateData } from './transport'

export const REVALIDATE = {
  home: 60,
  list: 45,
  popular: 120,
  recommendations: 300,
  recommendation: 120,
  taxonomy: 300,
  detail: 120,
  similar: 120,
  reviews: 90,
  chapters: 60,
  chapter: 90
} as const

export function catalogQuery(params: CatalogParams): Record<string, QueryValue> {
  return {
    q: params.q,
    type: params.type,
    status: params.status,
    format: params.format,
    subformat: params.subformat,
    genre: params.genre,
    theme: params.theme,
    author: params.author,
    artist: params.artist,
    min_chapters: params.minChapters,
    sort: params.sort,
    sort_order: params.sortOrder,
    page: params.page,
    offset: params.offset,
    limit: params.limit
  }
}

const TAXONOMY_TYPES: readonly TaxonomyType[] = [
  'genre',
  'theme',
  'format',
  'subformat',
  'author',
  'artist'
]

const POPULAR_PERIODS: readonly PopularPeriod[] = ['daily', 'weekly', 'all_time']

export function createEndpoints(fetchJson: FetchJson) {
  const withSchema = async <T>(
    path: string,
    query: Record<string, QueryValue> | undefined,
    revalidateSeconds: number,
    schema: Parameters<typeof validateData<T>>[0],
    options?: TransportOptions
  ): Promise<ApiResult<T>> => {
    const response = await fetchJson(path, query, {
      signal: options?.signal,
      revalidateSeconds
    })
    if (!response.ok) return response
    return validateData(schema, response.data)
  }

  return {
    home(limit = 10, options?: TransportOptions) {
      return withSchema('/home', { limit }, REVALIDATE.home, homeSchema, options)
    },

    seriesList(params: CatalogParams, options?: TransportOptions) {
      return withSchema('/series', catalogQuery(params), REVALIDATE.list, seriesListSchema, options)
    },

    latest(params: CatalogParams = {}, options?: TransportOptions) {
      return withSchema(
        '/series/latest',
        catalogQuery(params),
        REVALIDATE.list,
        seriesListSchema,
        options
      )
    },

    newSeries(params: CatalogParams = {}, options?: TransportOptions) {
      return withSchema(
        '/series/new',
        catalogQuery(params),
        REVALIDATE.list,
        seriesListSchema,
        options
      )
    },

    popular(period: PopularPeriod, cursor?: string, limit = 24, options?: TransportOptions) {
      if (!POPULAR_PERIODS.includes(period)) {
        return Promise.resolve<ApiResult<never>>({
          ok: false,
          error: { kind: 'invalid', code: 'invalid_request' }
        })
      }
      return withSchema(
        '/series/popular',
        { period, cursor, limit },
        REVALIDATE.popular,
        popularListSchema,
        options
      )
    },

    recommendationLists(options?: TransportOptions) {
      return withSchema(
        '/series/recommendations/lists',
        undefined,
        REVALIDATE.recommendations,
        recommendationListSchema.array(),
        options
      )
    },

    recommendations(slug: string, options?: TransportOptions) {
      return withSchema(
        `/series/recommendations/${encodeURIComponent(slug)}`,
        undefined,
        REVALIDATE.recommendation,
        recommendationSchema,
        options
      )
    },

    taxonomies(
      taxonomy: TaxonomyType,
      limit?: number,
      offset?: number,
      options?: TransportOptions
    ) {
      if (!TAXONOMY_TYPES.includes(taxonomy)) {
        return Promise.resolve<ApiResult<never>>({
          ok: false,
          error: { kind: 'invalid', code: 'invalid_request' }
        })
      }
      return withSchema(
        `/taxonomies/${taxonomy}`,
        { limit, offset },
        REVALIDATE.taxonomy,
        taxonomyListSchema,
        options
      )
    },

    filters(options?: TransportOptions) {
      return withSchema('/filters', undefined, REVALIDATE.taxonomy, filterOptionsSchema, options)
    },

    detail(id: string, options?: TransportOptions) {
      return withSchema(
        `/series/${encodeURIComponent(id)}`,
        undefined,
        REVALIDATE.detail,
        seriesSchema,
        options
      )
    },

    similar(id: string, options?: TransportOptions) {
      return withSchema(
        `/series/${encodeURIComponent(id)}/similar`,
        undefined,
        REVALIDATE.similar,
        similarSeriesSchema,
        options
      )
    },

    reviews(id: string, cursor?: string, limit = 10, options?: TransportOptions) {
      return withSchema(
        `/series/${encodeURIComponent(id)}/reviews`,
        { cursor, limit },
        REVALIDATE.reviews,
        reviewsSchema,
        options
      )
    },

    chapters(
      id: string,
      params: { cursor?: string; limit?: number; sortOrder?: 'asc' | 'desc'; all?: boolean } = {},
      options?: TransportOptions
    ) {
      return withSchema(
        `/series/${encodeURIComponent(id)}/chapters`,
        {
          cursor: params.cursor,
          limit: params.limit,
          sort_order: params.sortOrder,
          all: params.all ? 'true' : undefined
        },
        REVALIDATE.chapters,
        chapterListSchema,
        options
      )
    },

    chapter(id: string, options?: TransportOptions) {
      return withSchema(
        `/chapters/${encodeURIComponent(id)}`,
        undefined,
        REVALIDATE.chapter,
        chapterSchema,
        options
      )
    }
  }
}

export type Endpoints = ReturnType<typeof createEndpoints>
