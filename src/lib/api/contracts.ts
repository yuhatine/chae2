import { z } from 'zod'

// The API returns JSON from the comic service. These schemas describe only the
// fields Chae consumes and tolerate optional or null values defensively.

export const taxonomyEntrySchema = z.object({
  id: z.number().int().nullish(),
  name: z.string(),
  slug: z.string()
})

export const chapterLinkSchema = z.object({
  id: z.string(),
  number: z.union([z.number(), z.string()]).nullish(),
  url: z.string(),
  releasedAt: z.string().nullish()
})

export const seriesSchema = z.object({
  id: z.string(),
  title: z.string().default(''),
  alternativeTitle: z.string().nullish(),
  url: z.string().nullish(),
  format: z.string().nullish(),
  type: z.string().nullish(),
  country: z.unknown().nullish(),
  status: z.string().nullish(),
  releaseYear: z.unknown().nullish(),
  rating: z.number().nullish(),
  weightedScore: z.number().nullish(),
  ratingCount: z.number().int().nullish(),
  views: z.number().int().nullish(),
  bookmarks: z.number().int().nullish(),
  totalChapters: z.number().int().nullish(),
  latestChapter: chapterLinkSchema.nullish(),
  cover: z.string().nullish(),
  coverPortrait: z.string().nullish(),
  badge: z.string().nullish(),
  description: z.string().nullish(),
  genres: z.array(taxonomyEntrySchema).default([]),
  themes: z.array(taxonomyEntrySchema).default([]),
  subformats: z.array(taxonomyEntrySchema).default([]),
  authors: z.array(taxonomyEntrySchema).default([]),
  artists: z.array(taxonomyEntrySchema).default([]),
  updatedAt: z.string().nullish(),
  position: z.number().int().nullish()
})

export type Series = z.infer<typeof seriesSchema>
export type TaxonomyEntry = z.infer<typeof taxonomyEntrySchema>
export type ChapterLink = z.infer<typeof chapterLinkSchema>

const filtersSchema = z.object({
  q: z.string().nullish(),
  type: z.string().nullish(),
  status: z.string().nullish(),
  format: z.string().nullish(),
  subformat: z.array(z.string()).nullish(),
  minChapters: z.number().int().nullish(),
  genre: z.array(z.string()).nullish(),
  theme: z.array(z.string()).nullish(),
  author: z.array(z.string()).nullish(),
  artist: z.array(z.string()).nullish(),
  sort: z.string(),
  sortOrder: z.string(),
  sortLabel: z.string().nullish()
})

const paginationSchema = z.object({
  page: z.number().int(),
  offset: z.number().int(),
  limit: z.number().int(),
  count: z.number().int(),
  hasNext: z.boolean()
})

const cursorPaginationSchema = z.object({
  limit: z.number().int(),
  count: z.number().int(),
  hasNext: z.boolean(),
  nextCursor: z.string().nullish()
})

export const seriesListSchema = z.object({
  filters: filtersSchema,
  pagination: paginationSchema,
  items: z.array(seriesSchema)
})

export const popularListSchema = z.object({
  period: z.string(),
  pagination: cursorPaginationSchema,
  items: z.array(seriesSchema)
})

export const homeSchema = z.object({
  hero: z.array(seriesSchema).default([]),
  recommendations: z.array(seriesSchema).default([]),
  popularDaily: z.array(seriesSchema).default([]),
  projects: z.array(seriesSchema).default([]),
  latestUpdates: z.array(seriesSchema).default([])
})

export const recommendationListSchema = z.object({
  slug: z.string(),
  name: z.string(),
  description: z.string().nullish(),
  itemCount: z.number().int().default(0)
})

export const recommendationSchema = z.object({
  list: recommendationListSchema,
  items: z.array(seriesSchema).default([])
})

export const taxonomyListSchema = z.object({
  type: z.string(),
  count: z.number().int(),
  hasNext: z.boolean(),
  items: z.array(taxonomyEntrySchema).default([])
})

export const filterOptionsSchema = z.object({
  types: z.array(z.string()).default([]),
  statuses: z.array(z.string()).default([]),
  formats: z.array(z.string()).default([]),
  minChapters: z.array(z.number().int()).default([]),
  sorts: z.array(z.object({ key: z.string(), label: z.string() })).default([]),
  popularPeriods: z.array(z.string()).default([]),
  genre: z.array(taxonomyEntrySchema).default([]),
  theme: z.array(taxonomyEntrySchema).default([]),
  format: z.array(taxonomyEntrySchema).default([]),
  subformat: z.array(taxonomyEntrySchema).default([])
})

export const similarSeriesSchema = z.object({
  mangaId: z.string(),
  count: z.number().int(),
  items: z.array(seriesSchema).default([])
})

export const reviewSchema = z.object({
  id: z.string(),
  mangaId: z.string().nullish(),
  score: z.number().nullish(),
  text: z.string().default(''),
  isSpoiler: z.boolean().default(false),
  author: z
    .object({
      name: z.string().nullish(),
      username: z.string().nullish(),
      avatar: z.string().nullish()
    })
    .nullish(),
  createdAt: z.string().nullish()
})

export type Review = z.infer<typeof reviewSchema>

export const reviewsSchema = z.object({
  mangaId: z.string(),
  pagination: cursorPaginationSchema,
  items: z.array(reviewSchema).default([])
})

export const chapterSummarySchema = z.object({
  id: z.string(),
  mangaId: z.string().nullish(),
  number: z.union([z.number(), z.string()]).nullish(),
  title: z.string().nullish(),
  url: z.string(),
  thumbnail: z.string().nullish(),
  views: z.number().int().nullish(),
  releasedAt: z.string().nullish()
})

export type ChapterSummary = z.infer<typeof chapterSummarySchema>

export const chapterListSchema = z.object({
  mangaId: z.string(),
  sortOrder: z.string(),
  count: z.number().int(),
  hasNext: z.boolean(),
  nextCursor: z.string().nullish(),
  truncated: z.boolean().default(false),
  items: z.array(chapterSummarySchema).default([])
})

export const chapterImageSchema = z.object({
  page: z.number().int(),
  url: z.string(),
  lowResUrl: z.string().nullish(),
  width: z.number().int().nullish(),
  height: z.number().int().nullish()
})

export const chapterSchema = z.object({
  id: z.string(),
  mangaId: z.string().nullish(),
  number: z.union([z.number(), z.string()]).nullish(),
  title: z.string().nullish(),
  url: z.string(),
  thumbnail: z.string().nullish(),
  views: z.number().int().nullish(),
  releasedAt: z.string().nullish(),
  pageCount: z.number().int().default(0),
  previous: chapterLinkSchema.nullish(),
  next: chapterLinkSchema.nullish(),
  images: z.array(chapterImageSchema).default([])
})

export type Home = z.infer<typeof homeSchema>
export type SeriesList = z.infer<typeof seriesListSchema>
export type PopularList = z.infer<typeof popularListSchema>
export type Recommendation = z.infer<typeof recommendationSchema>
export type RecommendationList = z.infer<typeof recommendationListSchema>
export type TaxonomyList = z.infer<typeof taxonomyListSchema>
export type FilterOptions = z.infer<typeof filterOptionsSchema>
export type SimilarSeries = z.infer<typeof similarSeriesSchema>
export type Reviews = z.infer<typeof reviewsSchema>
export type ChapterList = z.infer<typeof chapterListSchema>
export type Chapter = z.infer<typeof chapterSchema>
export type ChapterImage = z.infer<typeof chapterImageSchema>

export interface CatalogParams {
  q?: string
  type?: string
  status?: string
  format?: string
  subformat?: string
  genre?: string
  theme?: string
  author?: string
  artist?: string
  minChapters?: number
  sort?: string
  sortOrder?: string
  page?: number
  offset?: number
  limit?: number
}

export type PopularPeriod = 'daily' | 'weekly' | 'all_time'
export type TaxonomyType = 'genre' | 'theme' | 'format' | 'subformat' | 'author' | 'artist'
