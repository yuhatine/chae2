import type { ChapterImage } from '@/lib/api/contracts'
import { resolveImageUrl } from '@/lib/api/image'

export type PageStatus = 'idle' | 'loading' | 'loaded' | 'error'

/**
 * Chooses the page image variant. Data Saver uses the API-provided low
 * resolution variant when it exists; no image query parameters are invented.
 */
export function resolveImageSrc(image: ChapterImage, dataSaver: boolean): string | null {
  const path = dataSaver && image.lowResUrl ? image.lowResUrl : image.url
  return resolveImageUrl(path)
}
