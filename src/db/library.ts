import { openDB, type DBSchema, type IDBPDatabase } from 'idb'
import { normalizeStoredRecord, type LibraryRecordV1 } from './library-schema'

interface LibraryDB extends DBSchema {
  series: {
    key: string
    value: LibraryRecordV1
  }
}

const DB_NAME = 'chae-library'
const DB_VERSION = 1

let connection: Promise<IDBPDatabase<LibraryDB>> | null = null

export function openLibrary(): Promise<IDBPDatabase<LibraryDB>> {
  if (!connection) {
    connection = openDB<LibraryDB>(DB_NAME, DB_VERSION, {
      upgrade(db) {
        if (!db.objectStoreNames.contains('series')) {
          db.createObjectStore('series', { keyPath: 'id' })
        }
      }
    })
    connection.catch(() => {
      connection = null
    })
  }
  return connection
}

export async function getLibraryRecords(): Promise<LibraryRecordV1[]> {
  try {
    const db = await openLibrary()
    const all = await db.getAll('series')
    return all
      .map((record) => normalizeStoredRecord(record))
      .filter((record): record is LibraryRecordV1 => record !== null)
  } catch {
    return []
  }
}

export async function putLibraryRecord(record: LibraryRecordV1): Promise<void> {
  const db = await openLibrary()
  await db.put('series', record)
}

export async function deleteLibraryRecord(id: string): Promise<void> {
  const db = await openLibrary()
  await db.delete('series', id)
}

export async function clearLibrary(): Promise<void> {
  const db = await openLibrary()
  await db.clear('series')
}

export function isQuotaError(error: unknown): boolean {
  return error instanceof DOMException && error.name === 'QuotaExceededError'
}
