import { describe, expect, it } from 'vitest'
import { buildQuery, parseJsonEnvelope, parseRetryAfter, validateData } from './transport'
import { classifyStatus } from './errors'
import { z } from 'zod'

function jsonResponse(body: unknown, init: ResponseInit = {}) {
  return new Response(JSON.stringify(body), {
    headers: { 'content-type': 'application/json', ...(init.headers ?? {}) },
    ...init
  })
}

describe('parseJsonEnvelope', () => {
  it('unwraps a success envelope', async () => {
    const result = await parseJsonEnvelope(jsonResponse({ ok: true, data: { value: 1 } }))
    expect(result).toEqual({ ok: true, data: { value: 1 } })
  })

  it('normalizes error envelopes and Retry-After', async () => {
    const result = await parseJsonEnvelope(
      jsonResponse(
        { ok: false, error: { code: 'rate_limited', message: 'slow down' } },
        { status: 429, headers: { 'retry-after': '12' } }
      )
    )
    expect(result).toEqual({
      ok: false,
      error: { kind: 'rate_limited', code: 'rate_limited', status: 429, retryAfterSeconds: 12 }
    })
  })

  it('maps upstream failures to safe categories without upstream messages', async () => {
    const result = await parseJsonEnvelope(
      jsonResponse(
        { ok: false, error: { code: 'upstream_error', message: 'secret host' } },
        { status: 502 }
      )
    )
    expect(result.ok).toBe(false)
    if (!result.ok) {
      expect(result.error.kind).toBe('upstream')
      expect(JSON.stringify(result)).not.toContain('secret host')
    }
  })

  it('reports malformed JSON and invalid envelopes as parse errors', async () => {
    const badJson = new Response('<html>nope</html>', { status: 200 })
    expect(await parseJsonEnvelope(badJson)).toEqual({
      ok: false,
      error: { kind: 'parse', code: 'invalid_response' }
    })

    const wrongShape = await parseJsonEnvelope(jsonResponse({ ok: true }))
    expect(wrongShape.ok).toBe(false)
    if (!wrongShape.ok) expect(wrongShape.error.kind).toBe('parse')
  })
})

describe('validateData', () => {
  it('accepts matching data and rejects schema drift', () => {
    const schema = z.object({ id: z.string(), items: z.array(z.string()).default([]) })
    expect(validateData(schema, { id: 'a' })).toEqual({ ok: true, data: { id: 'a', items: [] } })
    const invalid = validateData(schema, { id: 4 })
    expect(invalid.ok).toBe(false)
    if (!invalid.ok) expect(invalid.error.kind).toBe('parse')
  })
})

describe('helpers', () => {
  it('builds query strings without empty values', () => {
    expect(buildQuery({ q: 'solo', limit: 10, page: undefined, empty: '', flag: false })).toBe(
      '?q=solo&limit=10'
    )
    expect(buildQuery(undefined)).toBe('')
  })

  it('parses Retry-After seconds and dates', () => {
    expect(parseRetryAfter('30')).toBe(30)
    expect(parseRetryAfter(null)).toBeUndefined()
    expect(parseRetryAfter('not-a-date')).toBeUndefined()
  })

  it('classifies API error statuses', () => {
    expect(classifyStatus(429)).toBe('rate_limited')
    expect(classifyStatus(404, 'not_found')).toBe('not_found')
    expect(classifyStatus(400, 'invalid_request')).toBe('invalid')
    expect(classifyStatus(502, 'upstream_error')).toBe('upstream')
    expect(classifyStatus(503, 'overloaded')).toBe('overloaded')
    expect(classifyStatus(500)).toBe('server')
  })
})
