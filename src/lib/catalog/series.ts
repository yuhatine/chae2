import type { CatalogParams, Series } from '@/lib/api/contracts'
import { seriesSchema } from '@/lib/api/contracts'

export function dedupeSeries(items: Series[]): Series[] {
  const seen = new Set<string>()
  const out: Series[] = []
  for (const item of items) {
    if (seen.has(item.id)) continue
    seen.add(item.id)
    out.push(item)
  }
  return out
}

/**
 * Accepts a persisted library record from an older schema and fills only the
 * fields Chae can prove. Unknown ids or malformed records are rejected.
 */
export function normalizeStoredSeries(raw: unknown): Series | null {
  const parsed = seriesSchema.safeParse(raw)
  return parsed.success ? parsed.data : null
}

export function catalogParamsToQuery(params: CatalogParams): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null || value === '') continue
    search.set(key, String(value))
  }
  return search.toString()
}
