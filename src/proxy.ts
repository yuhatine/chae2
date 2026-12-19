import createMiddleware from 'next-intl/middleware'
import { routing } from '@/i18n/routing'

export default createMiddleware(routing)

export const config = {
  // Skip API proxy routes, Next internals, and any request with a file extension.
  matcher: ['/((?!api|cdn-img|_next|_vercel|.*\\..*).*)']
}
