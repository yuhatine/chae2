import type { NextConfig } from 'next'
import createNextIntlPlugin from 'next-intl/plugin'

const withNextIntl = createNextIntlPlugin()

const nextConfig: NextConfig = {
  distDir: process.env.CHAE_DIST_DIR ?? '.next',
  reactStrictMode: true,
  poweredByHeader: false,
  images: {
    // The API image proxy serves raw bytes from arbitrary paths under its own
    // origin. Chae renders those URLs with plain <img> elements so the Next
    // image optimizer never rewrites or caches them.
    unoptimized: true
  },
  async headers() {
    return [
      {
        source: '/:path*',
        headers: [
          { key: 'X-Content-Type-Options', value: 'nosniff' },
          { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
          { key: 'X-Frame-Options', value: 'DENY' }
        ]
      }
    ]
  }
}

export default withNextIntl(nextConfig)
