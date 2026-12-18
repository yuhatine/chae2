import { createEndpoints, type Endpoints } from './endpoints'
import type { FetchJson, TransportOptions, QueryValue } from './transport'
import { buildQuery, networkError, parseJsonEnvelope } from './transport'

export function serverApiBase(): string {
  const raw =
    process.env.API_BASE_URL ?? process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://127.0.0.1:8080'
  return raw.replace(/\/+$/, '')
}

function timeoutSignal(timeoutMs: number, extra?: AbortSignal): AbortSignal {
  const timeout = AbortSignal.timeout(timeoutMs)
  if (!extra) return timeout
  if (typeof AbortSignal.any === 'function') {
    return AbortSignal.any([timeout, extra])
  }
  return extra
}

const serverFetchJson: FetchJson = async (
  path: string,
  query?: Record<string, QueryValue>,
  options?: TransportOptions
): Promise<Awaited<ReturnType<FetchJson>>> => {
  const url = `${serverApiBase()}/v1${path}${buildQuery(query)}`
  let response: Response
  try {
    response = await fetch(url, {
      headers: { accept: 'application/json' },
      signal: timeoutSignal(12_000, options?.signal),
      ...(options?.revalidateSeconds !== undefined
        ? { next: { revalidate: options.revalidateSeconds } }
        : { cache: 'no-store' as const })
    })
  } catch {
    return { ok: false, error: networkError() }
  }
  return parseJsonEnvelope(response)
}

export const serverApi: Endpoints = createEndpoints(serverFetchJson)
