import { describe, expect, it, vi } from 'vitest'
import { apiOrigin, isImageProxyPath, resolveImageUrl } from './image'

const HASH = 'A'.repeat(43)

describe('image proxy URL resolution', () => {
  it('resolves only API proxy paths against the configured API origin', () => {
    expect(resolveImageUrl(`/cdn-img/proxy/${HASH}`)).toBe(`${apiOrigin()}/cdn-img/proxy/${HASH}`)
  })

  it('rejects absolute URLs, CDN hosts, and arbitrary paths', () => {
    expect(resolveImageUrl(`https://cdn.example.com/cdn-img/proxy/${HASH}`)).toBeNull()
    expect(resolveImageUrl(`http://127.0.0.1:8080/cdn-img/proxy/${HASH}`)).toBeNull()
    expect(resolveImageUrl(`/v1/series/123`)).toBeNull()
    expect(resolveImageUrl('/cdn-img/proxy/short')).toBeNull()
    expect(resolveImageUrl(`/cdn-img/proxy/${HASH}/extra`)).toBeNull()
    expect(resolveImageUrl('/cdn-img/proxy/../../etc/passwd')).toBeNull()
    expect(resolveImageUrl(null)).toBeNull()
    expect(resolveImageUrl('')).toBeNull()
  })

  it('accepts only URL-safe 43 character hashes', () => {
    expect(isImageProxyPath(`/cdn-img/proxy/${HASH}`)).toBe(true)
    expect(isImageProxyPath(`/cdn-img/proxy/${'a'.repeat(42)}=`)).toBe(false)
  })

  it('never returns a URL on another origin', () => {
    vi.stubEnv('NEXT_PUBLIC_API_BASE_URL', 'https://api.example.test/')
    expect(resolveImageUrl(`/cdn-img/proxy/${HASH}`)).toBe(
      `https://api.example.test/cdn-img/proxy/${HASH}`
    )
    vi.unstubAllEnvs()
  })
})
