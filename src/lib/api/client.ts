import { createEndpoints, type Endpoints } from './endpoints'
import type { ApiResult } from './errors'
import type { FetchJson, QueryValue, TransportOptions } from './transport'
import { buildQuery, networkError, parseJsonEnvelope } from './transport'

// Identical in-flight requests share one browser-side request so components
// rendered together do not double the API traffic.
const inflight = new Map<string, Promise<ApiResult<unknown>>>()

async function request(url: string, signal?: AbortSignal): Promise<ApiResult<unknown>> {
  let response: Response
  try {
    response = await fetch(url, {
      headers: { accept: 'application/json' },
      signal,
      cache: 'no-store'
    })
  } catch {
    return { ok: false, error: networkError() }
  }
  return parseJsonEnvelope(response)
}

const clientFetchJson: FetchJson = async (
  path: string,
  query?: Record<string, QueryValue>,
  options?: TransportOptions
) => {
  const url = `/api/comic/v1${path}${buildQuery(query)}`

  // Cancellation-sensitive readers share nothing with concurrent callers.
  if (options?.signal) {
    return request(url, options.signal)
  }

  const existing = inflight.get(url)
  if (existing) return existing

  const promise = request(url).finally(() => {
    if (inflight.get(url) === promise) {
      inflight.delete(url)
    }
  })
  inflight.set(url, promise)
  return promise
}

export const clientApi: Endpoints = createEndpoints(clientFetchJson)
