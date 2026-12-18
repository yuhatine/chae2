import { z } from 'zod'

export const catalogSearchSchema = z.object({
  q: z.string().max(256).optional(),
  type: z.string().optional(),
  status: z.string().optional(),
  format: z.string().optional(),
  subformat: z.string().optional(),
  genre: z.string().optional(),
  theme: z.string().optional(),
  author: z.string().optional(),
  artist: z.string().optional(),
  min_chapters: z.coerce.number().int().min(1).max(100000).optional(),
  sort: z.string().optional(),
  sort_order: z.enum(['asc', 'desc']).optional(),
  page: z.coerce.number().int().min(1).max(10000).optional(),
  limit: z.coerce.number().int().min(1).max(100).optional()
})

export type CatalogSearch = z.infer<typeof catalogSearchSchema>

export function parseCatalogSearch(raw: Record<string, string | string[] | undefined>): {
  params: CatalogSearch
  invalid: boolean
} {
  const single: Record<string, string> = {}
  let invalid = false
  for (const [key, value] of Object.entries(raw)) {
    if (Array.isArray(value)) {
      if (value.length > 0 && value[0] !== undefined) single[key] = value[0]
      invalid = true
    } else if (value !== undefined) {
      single[key] = value
    }
  }
  const parsed = catalogSearchSchema.safeParse(single)
  if (!parsed.success) {
    return { params: {}, invalid: true }
  }
  return { params: parsed.data, invalid }
}

export function catalogPageHref(search: CatalogSearch, page: number, pathname = '/search'): string {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(search)) {
    if (value === undefined || value === '' || value === null) continue
    params.set(key, String(value))
  }
  if (page > 1) {
    params.set('page', String(page))
  } else {
    params.delete('page')
  }
  const query = params.toString()
  return query ? `${pathname}?${query}` : pathname
}

export const SORT_KEYS = ['latest', 'new_manga', 'popularity', 'rating', 'title'] as const
export type SortKey = (typeof SORT_KEYS)[number]
