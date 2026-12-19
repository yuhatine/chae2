import { describe, expect, it } from 'vitest'
import { isImageProxyPath, resolveImageUrl } from './image'

const HASH = 'A'.repeat(43)

describe('image proxy URL resolution', () => {
  it('resolves only same-origin API proxy paths', () => {
    expect(resolveImageUrl(`/cdn-img/proxy/${HASH}`)).toBe(`/cdn-img/proxy/${HASH}`)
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
})
