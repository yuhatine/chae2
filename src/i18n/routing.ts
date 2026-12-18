import { defineRouting } from 'next-intl/routing'

export const locales = ['en-US', 'id-ID', 'ja-JP', 'es-ES'] as const
export type AppLocale = (typeof locales)[number]

export const routing = defineRouting({
  locales,
  defaultLocale: 'en-US',
  localePrefix: 'always',
  localeDetection: true,
  localeCookie: {
    name: 'NEXT_LOCALE',
    maxAge: 60 * 60 * 24 * 365,
    sameSite: 'lax'
  }
})
