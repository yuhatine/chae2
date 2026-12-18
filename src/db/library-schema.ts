import { z } from 'zod'

export interface LibraryChapter {
  id: string
  number: string | null
  releasedAt: string | null
}

export interface LibraryRecord {
  id: string
  title: string
  cover: string | null
  format: string | null
  status: string | null
  latestChapter: LibraryChapter | null
  totalChapters: number | null
  addedAt: number
  updatedAt: number
  lastCheckedAt: number | null
  seenChapterId: string | null
  hasNewChapter: boolean
  lastError: string | null
}

// Schema v1. Records are validated on every read so corrupt data is skipped
// instead of breaking the library.
export const libraryRecordSchema = z.object({
  id: z.string().min(1).max(64),
  title: z.string().min(1).max(512),
  cover: z.string().max(2048).nullable().default(null),
  format: z.string().max(64).nullable().default(null),
  status: z.string().max(64).nullable().default(null),
  latestChapter: z
    .object({
      id: z.string().min(1).max(64),
      number: z.string().max(32).nullable().default(null),
      releasedAt: z.string().max(64).nullable().default(null)
    })
    .nullable()
    .default(null),
  totalChapters: z.number().int().min(0).max(1_000_000).nullable().default(null),
  addedAt: z.number().int().min(0).max(4_102_444_800_000),
  updatedAt: z.number().int().min(0).max(4_102_444_800_000),
  lastCheckedAt: z.number().int().min(0).max(4_102_444_800_000).nullable().default(null),
  seenChapterId: z.string().max(64).nullable().default(null),
  hasNewChapter: z.boolean().default(false),
  lastError: z.string().max(512).nullable().default(null)
})

export type LibraryRecordV1 = z.infer<typeof libraryRecordSchema>

export const LIBRARY_SCHEMA_VERSION = 1

export interface LibraryExportFile {
  version: 1
  product: 'chae'
  exportedAt: string
  items: LibraryRecordV1[]
}

const exportFileSchema = z.object({
  version: z.literal(1),
  product: z.literal('chae'),
  exportedAt: z.string(),
  items: z.array(libraryRecordSchema)
})

/**
 * Reads a persisted or imported record and returns a validated record, or null
 * when the value is unusable. Used for corrupt storage, imports, and migrations.
 */
export function normalizeStoredRecord(raw: unknown): LibraryRecordV1 | null {
  const parsed = libraryRecordSchema.safeParse(raw)
  return parsed.success ? parsed.data : null
}

export function parseLibraryExport(raw: unknown): LibraryRecordV1[] | null {
  const parsed = exportFileSchema.safeParse(raw)
  if (!parsed.success) return null
  return parsed.data.items
}

export function hasNewChapter(record: LibraryRecordV1): boolean {
  if (!record.hasNewChapter) return false
  return Boolean(
    record.latestChapter && record.seenChapterId && record.latestChapter.id !== record.seenChapterId
  )
}

export function serializeLibraryExport(items: LibraryRecordV1[]): string {
  const file: LibraryExportFile = {
    version: 1,
    product: 'chae',
    exportedAt: new Date().toISOString(),
    items
  }
  return JSON.stringify(file, null, 2)
}
