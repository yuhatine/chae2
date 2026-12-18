/**
 * Runs an async worker over items with at most `limit` concurrent operations.
 * Failures must be handled inside the worker so one item cannot cancel the
 * rest of the batch.
 */
export async function mapBounded<T>(
  items: T[],
  limit: number,
  worker: (item: T, index: number) => Promise<void>
): Promise<void> {
  if (limit < 1) {
    throw new Error('mapBounded limit must be at least 1')
  }
  let cursor = 0
  const run = async () => {
    while (cursor < items.length) {
      const index = cursor++
      const item = items[index]
      if (item === undefined) return
      await worker(item, index)
    }
  }
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, () => run()))
}
