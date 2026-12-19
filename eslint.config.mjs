import { defineConfig } from 'eslint/config'
import next from 'eslint-config-next/core-web-vitals'
import nextTypescript from 'eslint-config-next/typescript'

export default defineConfig([
  ...next,
  ...nextTypescript,
  {
    ignores: [
      '.next/**',
      '.next-visual/**',
      'node_modules/**',
      'coverage/**',
      'playwright-report/**',
      'test-results/**'
    ]
  },
  {
    rules: {
      // Comic images come from the API image proxy with existing cache headers.
      // next/image would add a second optimizer layer and rewrite the service URL.
      '@next/next/no-img-element': 'off'
    }
  }
])
