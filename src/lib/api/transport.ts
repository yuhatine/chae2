import { z } from 'zod'
import type { ApiError, ApiResult } from './errors'
import { classifyStatus } from './errors'

export type QueryValue = string | number | boolean | null | undefined

export interface TransportOptions {
  signal?: AbortSignal
  revalidateSeconds?: number
}

export type FetchJson = (
  path: string,
  query?: Record<string, QueryValue>,
  options?: TransportOptions
) => Promise<ApiResult<unknown>>

const envelopeSchema = z.object({
  ok: z.literal(true),
  data: z.unknown()
})

const errorEnvelopeSchema = z.object({
  ok: z.literal(false),
  requestId: z.string().optional(),
  error: z.object({
    code: z.string(),
    message: z.string()
  })
})

export function parseRetryAfter(value: string | null): number | undefined {
  if (!value) return undefined
  const seconds = Number(value)
  if (Number.isFinite(seconds) && seconds >= 0) return Math.ceil(seconds)
  const date = Date.parse(value)
  if (Number.isNaN(date)) return undefined
  return Math.max(0, Math.ceil((date - Date.now()) / 1000))
}

export function buildQuery(query?: Record<string, QueryValue>): string {
  if (!query) return ''
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null || value === '') continue
    if (typeof value === 'boolean' && !value) continue
    params.set(key, String(value))
  }
  const serialized = params.toString()
  return serialized ? `?${serialized}` : ''
}

export function invalidResponseError(): ApiError {
  return { kind: 'parse', code: 'invalid_response' }
}

export function networkError(): ApiError {
  return { kind: 'offline', code: 'network_error' }
}

export function httpError(status: number, code: string, retryAfter?: number): ApiError {
  return {
    kind: classifyStatus(status, code),
    code,
    status,
    retryAfterSeconds: retryAfter
  }
}

export async function parseJsonEnvelope(response: Response): Promise<ApiResult<unknown>> {
  const retryAfter = parseRetryAfter(response.headers.get('retry-after'))
  let body: unknown
  try {
    body = await response.json()
  } catch {
    return { ok: false, error: invalidResponseError() }
  }

  if (!response.ok) {
    const parsedError = errorEnvelopeSchema.safeParse(body)
    if (parsedError.success) {
      return {
        ok: false,
        error: httpError(response.status, parsedError.data.error.code, retryAfter)
      }
    }
    return { ok: false, error: httpError(response.status, 'http_error', retryAfter) }
  }

  const parsed = envelopeSchema.safeParse(body)
  if (!parsed.success) {
    return { ok: false, error: invalidResponseError() }
  }

  return { ok: true, data: parsed.data.data }
}

export function validateData<T>(schema: z.ZodType<T>, data: unknown): ApiResult<T> {
  const parsed = schema.safeParse(data)
  if (!parsed.success) {
    return { ok: false, error: invalidResponseError() }
  }
  return { ok: true, data: parsed.data }
}
