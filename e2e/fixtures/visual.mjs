// Deterministic fixtures for visual regression snapshots. These mimic the
// real API envelope but keep titles, counts, and layout inputs stable across
// runs so screenshots compare the visual system, not live upstream data.

function cover(seed) {
  const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_'
  let out = ''
  for (let i = 0; i < 43; i++) {
    out += chars[(seed * 31 + i * 7) % chars.length]
  }
  return `/cdn-img/proxy/${out}`
}

function series(seed, overrides = {}) {
  return {
    id: `10000000-0000-4000-8000-${String(seed).padStart(12, '0')}`,
    title: `Visual Fixture Series ${String(seed).padStart(2, '0')}`,
    alternativeTitle: `Alternate Title ${seed}`,
    url: `https://s1.shinigami.mx/series/10000000-0000-4000-8000-${String(seed).padStart(12, '0')}`,
    format: seed % 2 === 0 ? 'Manhwa' : 'Manga',
    type: 'Project',
    status: 'Ongoing',
    releaseYear: '2026',
    rating: 8 + (seed % 10) / 10,
    ratingCount: 1200 + seed * 17,
    views: 100000 + seed * 4213,
    bookmarks: 9000 + seed * 311,
    totalChapters: 40 + seed,
    latestChapter: {
      id: `20000000-0000-4000-8000-${String(seed).padStart(12, '0')}`,
      number: 40 + seed,
      url: `https://s1.shinigami.mx/chapter/20000000-0000-4000-8000-${String(seed).padStart(12, '0')}`,
      releasedAt: '2026-12-18T06:38:32Z'
    },
    cover: cover(seed),
    coverPortrait: cover(seed + 50),
    badge: seed % 3 === 0 ? 'UP 2' : '',
    description:
      'A fixture synopsis used to verify typographic hierarchy, line length, and spacing ' +
      'for the redesigned series detail surface across all locales and styles.',
    genres: [
      { id: 1, name: 'Action', slug: 'action' },
      { id: 2, name: 'Comedy', slug: 'comedy' }
    ],
    themes: [
      { id: 3, name: 'Revenge', slug: 'revenge' },
      { id: 4, name: 'Magic', slug: 'magic' }
    ],
    subformats: [{ id: 5, name: 'Long Strip', slug: 'long-strip' }],
    authors: [
      { id: 6, name: 'Fixture Author', slug: 'fixture-author' },
      { id: 7, name: 'Second Author', slug: 'second-author' }
    ],
    artists: [{ id: 8, name: 'Fixture Artist', slug: 'fixture-artist' }],
    updatedAt: '2026-12-18T06:38:37Z',
    ...overrides
  }
}

const chapterItems = Array.from({ length: 10 }, (_, index) => {
  const number = 10 - index
  return {
    id: `20000000-0000-4000-8000-${String(number).padStart(12, '0')}`,
    mangaId: '10000000-0000-4000-8000-000000000001',
    number,
    title: number % 3 === 0 ? `Fixture Chapter Title ${number}` : '',
    url: `https://s1.shinigami.mx/chapter/20000000-0000-4000-8000-${String(number).padStart(12, '0')}`,
    thumbnail: '',
    views: 1200 - number * 13,
    releasedAt: '2026-12-18T06:38:32Z'
  }
})

const chapterDetail = {
  id: '20000000-0000-4000-8000-000000000010',
  mangaId: '10000000-0000-4000-8000-000000000001',
  number: 10,
  title: 'Fixture Chapter Title 10',
  url: 'https://s1.shinigami.mx/chapter/20000000-0000-4000-8000-000000000010',
  thumbnail: '',
  views: 1000,
  releasedAt: '2026-12-18T06:38:32Z',
  pageCount: 3,
  previous: {
    id: '20000000-0000-4000-8000-000000000009',
    number: 9,
    url: 'https://s1.shinigami.mx/chapter/20000000-0000-4000-8000-000000000009'
  },
  next: null,
  images: [
    { page: 1, url: cover(61), lowResUrl: cover(61), width: 800, height: 1200 },
    { page: 2, url: cover(62), lowResUrl: cover(62), width: 800, height: 1100 },
    { page: 3, url: cover(63), lowResUrl: cover(63), width: 800, height: 1180 }
  ]
}

const homeData = {
  hero: [series(1), series(2), series(3), series(4)],
  recommendations: [series(2), series(3), series(4), series(5), series(6), series(7)],
  popularDaily: Array.from({ length: 8 }, (_, index) =>
    series(8 + index, { views: 500000 - index * 42131 })
  ),
  projects: [series(16), series(17), series(18), series(19), series(20), series(21)],
  latestUpdates: [series(26), series(27), series(28), series(29), series(30)]
}

const catalogData = {
  filters: {
    q: '',
    type: '',
    status: '',
    format: '',
    subformat: [],
    genre: [],
    minChapters: null,
    sort: 'latest',
    sortOrder: 'desc'
  },
  pagination: { page: 1, offset: 0, limit: 24, count: 24, hasNext: true },
  items: Array.from({ length: 12 }, (_, index) => series(31 + index))
}

const popularData = {
  period: 'daily',
  pagination: { limit: 24, count: 8, hasNext: true, nextCursor: '8' },
  items: Array.from({ length: 8 }, (_, index) => series(41 + index))
}

const filterOptions = {
  types: ['project', 'mirror'],
  statuses: ['ongoing', 'completed', 'hiatus'],
  formats: ['manhwa', 'manga', 'manhua'],
  minChapters: [10, 50, 100, 200],
  sorts: [
    { key: 'new_manga', label: 'New series' },
    { key: 'latest', label: 'Latest update' },
    { key: 'popularity', label: 'Most popular' },
    { key: 'rating', label: 'Top rated' },
    { key: 'title', label: 'A-Z' }
  ],
  popularPeriods: ['daily', 'weekly', 'all_time'],
  genre: Array.from({ length: 8 }, (_, index) => ({
    id: 100 + index,
    name: `Genre ${index + 1}`,
    slug: `genre-${index + 1}`
  })),
  theme: Array.from({ length: 6 }, (_, index) => ({
    id: 200 + index,
    name: `Theme ${index + 1}`,
    slug: `theme-${index + 1}`
  })),
  format: [
    { id: 10, name: 'Manhwa', slug: 'manhwa' },
    { id: 11, name: 'Manga', slug: 'manga' },
    { id: 12, name: 'Manhua', slug: 'manhua' }
  ],
  subformat: [
    { id: 13, name: 'Long Strip', slug: 'long-strip' },
    { id: 14, name: 'Web Comic', slug: 'web-comic' }
  ]
}

const taxonomyList = (type) => ({
  type,
  count: 8,
  hasNext: false,
  items: Array.from({ length: 8 }, (_, index) => ({
    id: 300 + index,
    name: `${type} fixture ${index + 1}`,
    slug: `${type}-fixture-${index + 1}`
  }))
})

const seriesDetail = series(1, {
  description:
    'Fixture synopsis line one for hierarchy checks.\n\n' +
    'Fixture synopsis line two for spacing checks.\n\n' +
    'Fixture synopsis line three keeps the measure readable on wide screens.'
})

const similarData = {
  mangaId: '10000000-0000-4000-8000-000000000001',
  count: 4,
  items: [series(51), series(52), series(53), series(54)]
}

const reviewsData = {
  mangaId: '10000000-0000-4000-8000-000000000001',
  pagination: { limit: 10, count: 1, hasNext: false },
  items: [
    {
      id: 'r1',
      mangaId: '10000000-0000-4000-8000-000000000001',
      score: 9,
      text: 'A fixture review used to check reader review typography in both styles.',
      isSpoiler: false,
      author: { name: 'Fixture Reviewer', username: 'reviewer', avatar: cover(70) },
      createdAt: '2026-12-18T06:38:32Z'
    }
  ]
}

const chapterListData = {
  mangaId: '10000000-0000-4000-8000-000000000001',
  sortOrder: 'desc',
  count: 10,
  hasNext: false,
  nextCursor: null,
  truncated: false,
  items: chapterItems
}

export function apiFixture(pathname) {
  if (pathname === '/v1/home') return homeData
  if (pathname === '/v1/series') return catalogData
  if (pathname === '/v1/series/latest' || pathname === '/v1/series/new') return catalogData
  if (pathname === '/v1/series/popular') return popularData
  if (pathname === '/v1/series/recommendations/lists') {
    return [
      { slug: 'home', name: 'Home Collection', description: 'Fixture collection', itemCount: 6 }
    ]
  }
  if (pathname.startsWith('/v1/series/recommendations/')) {
    return {
      list: {
        slug: 'home',
        name: 'Home Collection',
        description: 'Fixture collection',
        itemCount: 6
      },
      items: homeData.recommendations
    }
  }
  if (pathname.startsWith('/v1/taxonomies/')) {
    return taxonomyList(pathname.split('/').pop() ?? 'genre')
  }
  if (pathname === '/v1/filters') return filterOptions
  if (/^\/v1\/series\/[^/]+\/similar$/.test(pathname)) return similarData
  if (/^\/v1\/series\/[^/]+\/reviews$/.test(pathname)) return reviewsData
  if (/^\/v1\/series\/[^/]+\/chapters$/.test(pathname)) return chapterListData
  if (/^\/v1\/series\/[^/]+$/.test(pathname)) return seriesDetail
  if (/^\/v1\/chapters\/[^/]+$/.test(pathname)) return chapterDetail
  return []
}

export const FIXTURE_SERIES_ID = '10000000-0000-4000-8000-000000000001'
export const FIXTURE_CHAPTER_ID = '20000000-0000-4000-8000-000000000010'

export function libraryFixtureItems() {
  return [series(1), series(2)].map((item, index) => ({
    id: item.id,
    title: item.title,
    cover: cover(81 + index),
    format: item.format,
    status: item.status,
    latestChapter: {
      id: item.latestChapter.id,
      number: String(item.latestChapter.number),
      releasedAt: null
    },
    totalChapters: item.totalChapters,
    addedAt: 1_700_000_000_000 + index,
    updatedAt: 1_700_000_000_000 + index,
    lastCheckedAt: 1_700_000_010_000,
    seenChapterId: index === 0 ? null : item.latestChapter.id,
    hasNewChapter: index === 1,
    lastError: null
  }))
}

export function coverSvg(seed) {
  const first = seed.length > 0 ? seed.charCodeAt(0) : 65
  const sixth = seed.length > 5 ? seed.charCodeAt(5) : 65
  const tone = 150 + (first % 40)
  const accent = 70 + (sixth % 30)
  return `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="600" viewBox="0 0 400 600">
    <rect width="400" height="600" fill="rgb(${tone},${tone},${tone - 4})"/>
    <rect x="28" y="28" width="344" height="544" fill="none" stroke="rgb(${accent},${accent},${accent})" stroke-width="4"/>
    <rect x="52" y="340" width="296" height="18" fill="rgb(${accent},${accent},${accent})"/>
    <rect x="52" y="378" width="220" height="12" fill="rgb(${accent + 30},${accent + 30},${accent + 28})"/>
    <rect x="52" y="406" width="260" height="12" fill="rgb(${accent + 30},${accent + 30},${accent + 28})"/>
  </svg>`
}
