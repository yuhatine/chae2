import { describe, expect, it } from 'vitest'
import { mapBounded } from './map-bounded'

describe('mapBounded', () => {
  it('never exceeds the concurrency limit', async () => {
    let active = 0
    let maxActive = 0
    await mapBounded([1, 2, 3, 4, 5, 6], 2, async () => {
      active += 1
      maxActive = Math.max(maxActive, active)
      await new Promise((resolve) => setTimeout(resolve, 5))
      active -= 1
    })
    expect(maxActive).toBeLessThanOrEqual(2)
  })

  it('processes every item', async () => {
    const seen: number[] = []
    await mapBounded([1, 2, 3, 4], 3, async (item) => {
      seen.push(item)
    })
    expect(seen.sort()).toEqual([1, 2, 3, 4])
  })
})
