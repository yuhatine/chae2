import { openDB, type DBSchema, type IDBPDatabase } from 'idb'

export interface ReadingProgress {
  chapterId: string
  seriesId: string
  chapterNumber: string | null
  page: number
  totalPages: number
  updatedAt: number
}

interface ProgressDB extends DBSchema {
  progress: {
    key: string
    value: ReadingProgress
  }
}

const DB_NAME = 'chae-progress'
const DB_VERSION = 1

let connection: Promise<IDBPDatabase<ProgressDB>> | null = null

function openProgress(): Promise<IDBPDatabase<ProgressDB>> {
  if (!connection) {
    connection = openDB<ProgressDB>(DB_NAME, DB_VERSION, {
      upgrade(db) {
        if (!db.objectStoreNames.contains('progress')) {
          db.createObjectStore('progress', { keyPath: 'chapterId' })
        }
      }
    })
    connection.catch(() => {
      connection = null
    })
  }
  return connection
}

export async function getProgress(chapterId: string): Promise<ReadingProgress | null> {
  try {
    const db = await openProgress()
    return (await db.get('progress', chapterId)) ?? null
  } catch {
    return null
  }
}

export async function getSeriesProgress(seriesId: string): Promise<ReadingProgress | null> {
  try {
    const db = await openProgress()
    const records = await db.getAll('progress')
    return (
      records
        .filter((record) => record.seriesId === seriesId)
        .sort((a, b) => b.updatedAt - a.updatedAt)[0] ?? null
    )
  } catch {
    return null
  }
}

export async function saveProgress(progress: ReadingProgress): Promise<void> {
  try {
    const db = await openProgress()
    await db.put('progress', progress)
  } catch {
    // Progress persistence is best-effort and must never interrupt reading.
  }
}

export async function clearProgress(): Promise<void> {
  try {
    const db = await openProgress()
    await db.clear('progress')
  } catch {
    // Clearing local data is best-effort.
  }
}

export async function clearChapterProgress(chapterId: string): Promise<void> {
  try {
    const db = await openProgress()
    await db.delete('progress', chapterId)
  } catch {
    // Best-effort cleanup.
  }
}

export async function getProgressBySeries(
  seriesIds: string[]
): Promise<Record<string, ReadingProgress>> {
  if (seriesIds.length === 0) return {};
  try {
    const db = await openProgress();
    const wanted = new Set(seriesIds);
    const records = await db.getAll('progress');
    const out: Record<string, ReadingProgress> = {};
    for (const record of records) {
      if (!wanted.has(record.seriesId)) continue;
      const current = out[record.seriesId];
      if (!current || record.updatedAt > current.updatedAt) {
        out[record.seriesId] = record;
      }
    }
    return out;
  } catch {
    return {};
  }
}
