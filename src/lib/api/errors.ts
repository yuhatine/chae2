export type ApiErrorKind =
  | 'offline'
  | 'rate_limited'
  | 'not_found'
  | 'invalid'
  | 'upstream'
  | 'overloaded'
  | 'server'
  | 'parse'

export interface ApiError {
  kind: ApiErrorKind
  code: string
  status?: number
  retryAfterSeconds?: number
}

export type ApiResult<T> = { ok: true; data: T } | { ok: false; error: ApiError }

export const API_ERROR_CODES = [
  'invalid_request',
  'not_found',
  'method_not_allowed',
  'request_too_large',
  'rate_limited',
  'internal_error',
  'request_failed',
  'upstream_unavailable',
  'overloaded',
  'upstream_error',
  'image_fetch_failed',
  'image_too_large',
  'invalid_image_content',
  'invalid_image_reference'
] as const

export function classifyStatus(status: number, code?: string): ApiErrorKind {
  if (status === 429 || code === 'rate_limited') return 'rate_limited'
  if (status === 404 || code === 'not_found') return 'not_found'
  if (status === 400 || code === 'invalid_request') return 'invalid'
  if (status === 503 || code === 'overloaded' || code === 'upstream_unavailable') {
    return code === 'overloaded' ? 'overloaded' : 'upstream'
  }
  if (status === 502 || code === 'upstream_error') return 'upstream'
  if (status >= 500) return 'server'
  return 'invalid'
}

export function errorMessageKey(error: ApiError): string {
  switch (error.kind) {
    case 'offline':
      return 'errors.offlineBody'
    case 'rate_limited':
      return 'errors.rateLimitedBody'
    case 'not_found':
      return 'errors.notFoundBody'
    case 'invalid':
      return 'errors.invalidBody'
    case 'upstream':
    case 'overloaded':
      return 'errors.upstreamBody'
    default:
      return 'errors.errorBody'
  }
}

export function errorTitleKey(error: ApiError): string {
  switch (error.kind) {
    case 'offline':
      return 'errors.offlineTitle'
    case 'rate_limited':
      return 'errors.rateLimitedTitle'
    case 'not_found':
      return 'errors.notFoundTitle'
    case 'invalid':
      return 'errors.invalidTitle'
    case 'upstream':
    case 'overloaded':
      return 'errors.upstreamTitle'
    default:
      return 'errors.errorTitle'
  }
}
