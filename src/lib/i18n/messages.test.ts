import { describe, expect, it } from 'vitest'
import en from '@/messages/en-US.json'
import id from '@/messages/id-ID.json'
import ja from '@/messages/ja-JP.json'
import es from '@/messages/es-ES.json'

const dictionaries = { 'en-US': en, 'id-ID': id, 'ja-JP': ja, 'es-ES': es }

type JsonObject = Record<string, unknown>

function collectKeys(value: JsonObject, prefix: string, keys: Set<string>): Set<string> {
  for (const [key, child] of Object.entries(value)) {
    const path = prefix ? `${prefix}.${key}` : key
    if (child !== null && typeof child === 'object' && !Array.isArray(child)) {
      collectKeys(child as JsonObject, path, keys)
    } else {
      keys.add(path)
    }
  }
  return keys
}

function collectStrings(
  value: JsonObject,
  prefix: string,
  entries: Array<[string, string]>
): Array<[string, string]> {
  for (const [key, child] of Object.entries(value)) {
    const path = prefix ? `${prefix}.${key}` : key
    if (child !== null && typeof child === 'object' && !Array.isArray(child)) {
      collectStrings(child as JsonObject, path, entries)
    } else if (typeof child === 'string') {
      entries.push([path, child])
    }
  }
  return entries
}

describe('translation dictionaries', () => {
  const baseKeys = collectKeys(en as unknown as JsonObject, '', new Set())

  it('have identical key sets in every locale', () => {
    for (const [locale, dictionary] of Object.entries(dictionaries)) {
      const keys = collectKeys(dictionary as unknown as JsonObject, '', new Set())
      const missing = [...baseKeys].filter((key) => !keys.has(key))
      const extra = [...keys].filter((key) => !baseKeys.has(key))
      expect(missing, `${locale} missing keys`).toEqual([])
      expect(extra, `${locale} unexpected keys`).toEqual([])
    }
  })

  it('keep non-English strings non-empty and translated', () => {
    const englishStrings = new Map(collectStrings(en as unknown as JsonObject, '', []))
    for (const [locale, dictionary] of Object.entries(dictionaries)) {
      if (locale === 'en-US') continue
      const entries = collectStrings(dictionary as unknown as JsonObject, '', [])
      for (const [key, value] of entries) {
        expect(value.trim(), `${locale} ${key} is empty`).not.toBe('')
        const english = englishStrings.get(key)
        const borrowedTerms = new Set(['search.subformat', 'search.resultsFor'])
        if (
          english &&
          !borrowedTerms.has(key) &&
          /^[A-Za-z][A-Za-z0-9 .,:'!?-]*$/.test(english) &&
          english.length > 8
        ) {
          // Long natural-language English strings should not be copied verbatim.
          if (value === english) {
            expect.fail(`${locale} ${key} still contains the English source string`)
          }
        }
      }
    }
  })

  it('contain no em dashes or emoji in any locale', () => {
    for (const [locale, dictionary] of Object.entries(dictionaries)) {
      for (const [key, value] of collectStrings(dictionary as unknown as JsonObject, '', [])) {
        expect(value.includes('—'), `${locale} ${key} contains an em dash`).toBe(false)
        expect(
          /[\u{1F000}-\u{1FAFF}\u{2600}-\u{27BF}]/u.test(value),
          `${locale} ${key} contains an emoji`
        ).toBe(false)
      }
    }
  })
})
