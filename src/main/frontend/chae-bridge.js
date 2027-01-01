/*
 * Chae browser bridge.
 *
 * The Vaadin UI keeps browser storage canonical: this module reads the legacy
 * localStorage/IndexedDB schemas, writes them back in the same shape, and
 * provides the small client-side behaviors that must not flood the server
 * (auto-scroll, opt-in pinch zoom, visible-page observation, image retry).
 */

const PREF_KEY = 'chae-preferences'
const REFRESH_KEY = 'chae-library-last-refresh'
const LIB_DB = 'chae-library'
const LIB_STORE = 'series'
const PROGRESS_DB = 'chae-progress'
const PROGRESS_STORE = 'progress'

function openDb(name, store, keyPath) {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(name, 1)
    request.onupgradeneeded = () => {
      const db = request.result
      if (!db.objectStoreNames.contains(store)) {
        db.createObjectStore(store, { keyPath })
      }
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error)
  })
}

function withStore(name, store, keyPath, mode, action) {
  return openDb(name, store, keyPath).then(
    (db) =>
      new Promise((resolve, reject) => {
        const transaction = db.transaction(store, mode)
        const objectStore = transaction.objectStore(store)
        const result = action(objectStore)
        transaction.oncomplete = () => {
          db.close()
          resolve(result)
        }
        transaction.onerror = () => {
          db.close()
          reject(transaction.error)
        }
      })
  )
}

function getAll(name, store, keyPath) {
  return openDb(name, store, keyPath).then(
    (db) =>
      new Promise((resolve, reject) => {
        const transaction = db.transaction(store, 'readonly')
        const request = transaction.objectStore(store).getAll()
        request.onsuccess = () => resolve(request.result || [])
        request.onerror = () => reject(request.error)
        transaction.oncomplete = () => db.close()
      })
  )
}

function parseState(json) {
  try {
    const parsed = JSON.parse(json)
    return parsed && parsed.state ? parsed.state : parsed || {}
  } catch {
    return {}
  }
}

let lastPreferences = null

function applyPreferencesToDocument(state) {
  if (!state) return
  lastPreferences = state
  const root = document.documentElement
  const dark =
    state.theme === 'dark' ||
    (state.theme === 'system' && window.matchMedia('(prefers-color-scheme: dark)').matches)
  root.setAttribute('data-style', state.visualStyle === 'neobrutalism' ? 'neobrutalism' : 'monochrome')
  root.setAttribute('data-theme', dark ? 'dark' : 'light')
  root.setAttribute('data-surface', state.surface === 'ink' ? 'ink' : 'paper')
  root.setAttribute('data-contrast', state.contrast === 'strong' ? 'strong' : 'normal')
  root.setAttribute('data-motion', state.reducedMotion === 'always' ? 'reduce' : 'system')
  root.style.setProperty('--text-scale', String((Number(state.textScale) || 100) / 100))
  let meta = document.querySelector('meta[name="theme-color"]')
  if (!meta && document.head) {
    meta = document.createElement('meta')
    meta.setAttribute('name', 'theme-color')
    document.head.appendChild(meta)
  }
  if (meta) {
    const neobrutal = state.visualStyle === 'neobrutalism'
    meta.setAttribute(
      'content',
      neobrutal ? (dark ? '#0d0d0d' : '#f4f4f0') : dark ? '#111110' : '#ffffff'
    )
  }
}

if (typeof window !== 'undefined') {
  const media = window.matchMedia('(prefers-color-scheme: dark)')
  media.addEventListener('change', () => {
    if (lastPreferences && lastPreferences.theme === 'system') {
      applyPreferencesToDocument(lastPreferences)
    }
  })
  window.addEventListener('storage', (event) => {
    if (event.key === PREF_KEY && event.newValue) {
      applyPreferencesToDocument(parseState(event.newValue))
    }
  })
}

const reader = {
  autoScroll: { frame: 0, last: null, state: 'idle', speed: 70, element: null, handlers: null },
  pinch: { element: null, enabled: false, zoom: 1, startDistance: 0, startZoom: 1 },

  notify(element, event) {
    if (element && element.$server) element.$server.autoScrollEvent(event)
  },

  startAutoScroll(element, speed) {
    this.stopAutoScroll(element, true)
    const auto = this.autoScroll
    auto.element = element
    auto.speed = Number(speed) || 70
    auto.state = 'running'
    auto.last = null
    const step = (timestamp) => {
      if (auto.state !== 'running') return
      if (auto.last !== null) {
        const delta = Math.min(64, timestamp - auto.last)
        window.scrollBy(0, (auto.speed * delta) / 1000)
        const atEnd = window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 2
        if (atEnd) {
          auto.state = 'idle'
          this.notify(element, 'end')
          return
        }
      }
      auto.last = timestamp
      auto.frame = requestAnimationFrame(step)
    }
    auto.frame = requestAnimationFrame(step)
    const pauseOnce = (event) => {
      if (auto.state !== 'running') return
      auto.state = 'paused'
      cancelAnimationFrame(auto.frame)
      this.notify(element, event)
    }
    const handlers = {
      wheel: () => pauseOnce('manual'),
      touchstart: () => pauseOnce('manual'),
      keydown: (event) => {
        if (['PageUp', 'PageDown', 'ArrowUp', 'ArrowDown', 'Home', 'End'].includes(event.key)) {
          pauseOnce('manual')
        }
      },
      visibility: () => {
        if (document.visibilityState === 'hidden') pauseOnce('visibility')
      }
    }
    auto.handlers = handlers
    window.addEventListener('wheel', handlers.wheel, { passive: true })
    window.addEventListener('touchstart', handlers.touchstart, { passive: true })
    window.addEventListener('keydown', handlers.keydown)
    document.addEventListener('visibilitychange', handlers.visibility)
  },

  pauseAutoScroll(element) {
    if (this.autoScroll.state !== 'running') return
    this.autoScroll.state = 'paused'
    cancelAnimationFrame(this.autoScroll.frame)
    this.notify(element, 'manual')
  },

  resumeAutoScroll(element, speed) {
    this.startAutoScroll(element, speed)
  },

  stopAutoScroll(element, silent) {
    const auto = this.autoScroll
    auto.state = 'idle'
    cancelAnimationFrame(auto.frame)
    if (auto.handlers) {
      window.removeEventListener('wheel', auto.handlers.wheel)
      window.removeEventListener('touchstart', auto.handlers.touchstart)
      window.removeEventListener('keydown', auto.handlers.keydown)
      document.removeEventListener('visibilitychange', auto.handlers.visibility)
      auto.handlers = null
    }
    if (!silent && element) this.notify(element, 'stopped')
  },

  setSpeed(speed) {
    this.autoScroll.speed = Number(speed) || 70
  },

  enablePinchZoom(element, enabled) {
    const pinch = this.pinch
    if (pinch.element && pinch.handlers) {
      pinch.element.removeEventListener('touchstart', pinch.handlers.start)
      pinch.element.removeEventListener('touchmove', pinch.handlers.move, { passive: false })
      pinch.element.removeEventListener('touchend', pinch.handlers.end)
      pinch.element.removeEventListener('touchcancel', pinch.handlers.end)
      pinch.handlers = null
    }
    pinch.element = element
    pinch.enabled = Boolean(enabled)
    if (!pinch.enabled || !element) return
    const distance = (touches) => {
      const first = touches.item(0)
      const second = touches.item(1)
      if (!first || !second) return 0
      return Math.hypot(first.clientX - second.clientX, first.clientY - second.clientY)
    }
    const handlers = {
      start: (event) => {
        if (event.touches.length === 2) {
          pinch.startDistance = distance(event.touches)
          pinch.startZoom = pinch.zoom
        }
      },
      move: (event) => {
        if (event.touches.length !== 2 || pinch.startDistance <= 0) return
        event.preventDefault()
        const current = distance(event.touches)
        if (current <= 0) return
        const next = Math.min(3, Math.max(1, pinch.startZoom * (current / pinch.startDistance)))
        this.setZoom(Math.round(next * 100) / 100)
      },
      end: (event) => {
        if (event.touches.length < 2) pinch.startDistance = 0
      }
    }
    pinch.handlers = handlers
    element.addEventListener('touchstart', handlers.start, { passive: true })
    element.addEventListener('touchmove', handlers.move, { passive: false })
    element.addEventListener('touchend', handlers.end, { passive: true })
    element.addEventListener('touchcancel', handlers.end, { passive: true })
  },

  setZoom(value) {
    const pinch = this.pinch
    pinch.zoom = Math.min(3, Math.max(1, Number(value) || 1))
    if (pinch.element) {
      pinch.element.style.setProperty('--reader-zoom', String(pinch.zoom))
    }
    const label = document.getElementById('chae-zoom-label')
    if (label) label.textContent = Math.round(pinch.zoom * 100) + '%'
  },

  zoomBy(delta) {
    this.setZoom(this.pinch.zoom + delta)
  },

  resetZoom() {
    this.setZoom(1)
  },

  setupKeyboard(element) {
    if (!element || element.dataset.chaeKeyboardReady === 'true') return
    element.dataset.chaeKeyboardReady = 'true'
    document.addEventListener('keydown', (event) => {
      const target = event.target
      if (
        target &&
        target.closest &&
        target.closest('input, textarea, select, [contenteditable="true"], [role="dialog"]')
      ) {
        return
      }
      const pinchEnabled = this.pinch.enabled
      if (event.key === '+' || event.key === '=') {
        if (pinchEnabled) {
          this.zoomBy(0.25)
          event.preventDefault()
        }
        return
      }
      if (event.key === '-' || event.key === '_') {
        if (pinchEnabled) {
          this.zoomBy(-0.25)
          event.preventDefault()
        }
        return
      }
      if (event.key === '0') {
        if (pinchEnabled) {
          this.resetZoom()
          event.preventDefault()
        }
        return
      }
      if (element.dataset.readerMode !== 'paged') return
      const rtl = element.dataset.readerDirection === 'rtl'
      const forward =
        event.key === 'PageDown' ||
        event.key === ' ' ||
        (event.key === 'ArrowRight' && !rtl) ||
        (event.key === 'ArrowLeft' && rtl)
      const back =
        event.key === 'PageUp' ||
        (event.key === 'ArrowLeft' && !rtl) ||
        (event.key === 'ArrowRight' && rtl)
      if (forward) {
        event.preventDefault()
        if (element.$server) element.$server.nextPage()
      } else if (back) {
        event.preventDefault()
        if (element.$server) element.$server.previousPage()
      } else if (event.key === 'Home') {
        event.preventDefault()
        if (element.$server) element.$server.firstPage()
      } else if (event.key === 'End') {
        event.preventDefault()
        if (element.$server) element.$server.lastPage()
      }
    })
  },

  observePages(element) {
    if (!element || element.dataset.chaeObserverReady === 'true') return
    element.dataset.chaeObserverReady = 'true'
    const pages = element.querySelectorAll('[data-chae-page]')
    if (!pages.length) return
    let timer = 0
    let pending = null
    const schedule = (page) => {
      if (page === pending) return
      pending = page
      clearTimeout(timer)
      timer = setTimeout(() => {
        if (element.$server) element.$server.pageVisible(page)
      }, 350)
    }
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) schedule(Number(entry.target.dataset.chaePage))
        }
      },
      { rootMargin: '-45% 0px -45% 0px' }
    )
    pages.forEach((page) => observer.observe(page))
    this.scrollToPage = (page) => {
      const target = element.querySelector('[data-chae-page="' + Number(page) + '"]')
      if (target) target.scrollIntoView({ block: 'start', behavior: 'auto' })
    }
  },

  scrollToPage(page) {
    if (this.scrollToPage) this.scrollToPage(page)
  },

  setupPageErrors(element) {
    if (!element) return
    element.querySelectorAll('[data-chae-page]').forEach((page) => {
      const image = page.querySelector('img[data-chae-src]')
      const error = page.querySelector('.chae-page-error')
      if (!image || !error) return
      image.addEventListener('error', () => {
        image.style.display = 'none'
        error.hidden = false
      })
      image.addEventListener('load', () => {
        error.hidden = true
        image.style.display = ''
      })
      const retry = error.querySelector('button')
      if (retry) {
        retry.addEventListener('click', () => {
          error.hidden = true
          image.style.display = ''
          image.src = image.dataset.chaeSrc + '?retry=' + Date.now()
        })
      }
    })
  },


  setupChrome(element) {
    if (!element || element.dataset.chaeChromeReady === 'true') return
    element.dataset.chaeChromeReady = 'true'
    const readerRoot = () => element.querySelector('.chae-reader') || element
    let down = null
    element.addEventListener('pointerdown', (event) => {
      down = { x: event.clientX, y: event.clientY, time: Date.now(), id: event.pointerId }
    }, { passive: true })
    element.addEventListener('pointerup', (event) => {
      if (!down || down.id !== event.pointerId) return
      const moved = Math.hypot(event.clientX - down.x, event.clientY - down.y)
      const elapsed = Date.now() - down.time
      down = null
      if (moved > 10 || elapsed > 400) return
      const target = event.target
      if (target && target.closest && target.closest('a, button, input, select, textarea, [role="dialog"], .reader-chrome, .reader-resume, .chae-page-error')) return
      const width = window.innerWidth || 1
      const height = window.innerHeight || 1
      const centerX = event.clientX >= width * 0.3 && event.clientX <= width * 0.7
      const centerY = event.clientY >= height * 0.2 && event.clientY <= height * 0.8
      if (!centerX || !centerY) return
      readerRoot().classList.toggle('chae-chrome-visible')
    }, { passive: true })
    element.addEventListener('pointercancel', () => { down = null }, { passive: true })
  },

  setupOfflineBanner() {
    const update = () => {
      const banner = document.getElementById('chae-offline-banner')
      if (banner) banner.hidden = navigator.onLine
      const readerOffline = document.getElementById('chae-reader-offline')
      if (readerOffline) readerOffline.hidden = navigator.onLine
    }
    if (!window.__chaeOfflineInstalled) {
      window.__chaeOfflineInstalled = true
      window.addEventListener('online', update)
      window.addEventListener('offline', update)
    }
    update()
  }
}

window.chaeBridge = {
  read() {
    const preferences = window.localStorage.getItem(PREF_KEY)
    const lastRefresh = Number(window.localStorage.getItem(REFRESH_KEY)) || null
    return Promise.all([
      getAll(LIB_DB, LIB_STORE, 'id').catch(() => []),
      getAll(PROGRESS_DB, PROGRESS_STORE, 'chapterId').catch(() => [])
    ]).then(([library, progress]) =>
      JSON.stringify({ preferences, library, progress, lastRefresh })
    )
  },

  storePreferences(json) {
    try {
      window.localStorage.setItem(PREF_KEY, json)
    } catch {
      /* storage may be unavailable; the session still keeps the value */
    }
  },

  applyPreferences(json) {
    applyPreferencesToDocument(parseState(json))
  },

  putLibrary(json) {
    return withStore(LIB_DB, LIB_STORE, 'id', 'readwrite', (store) => store.put(JSON.parse(json))).catch(() => {})
  },

  deleteLibrary(id) {
    return withStore(LIB_DB, LIB_STORE, 'id', 'readwrite', (store) => store.delete(id)).catch(() => {})
  },

  replaceLibrary(json) {
    const items = JSON.parse(json)
    return withStore(LIB_DB, LIB_STORE, 'id', 'readwrite', (store) => {
      store.clear()
      items.forEach((item) => store.put(item))
    }).catch(() => {})
  },

  clearLibrary() {
    return withStore(LIB_DB, LIB_STORE, 'id', 'readwrite', (store) => store.clear()).catch(() => {})
  },

  putProgress(json) {
    return withStore(PROGRESS_DB, PROGRESS_STORE, 'chapterId', 'readwrite', (store) =>
      store.put(JSON.parse(json))
    ).catch(() => {})
  },

  clearProgress() {
    return withStore(PROGRESS_DB, PROGRESS_STORE, 'chapterId', 'readwrite', (store) => store.clear()).catch(() => {})
  },

  setLastRefresh(value) {
    try {
      if (value) window.localStorage.setItem(REFRESH_KEY, String(value))
      else window.localStorage.removeItem(REFRESH_KEY)
    } catch {
      /* ignore */
    }
  },

  clearLocalData() {
    try {
      window.localStorage.removeItem(PREF_KEY)
      window.localStorage.removeItem(REFRESH_KEY)
    } catch {
      /* ignore */
    }
    return Promise.all([
      withStore(LIB_DB, LIB_STORE, 'id', 'readwrite', (store) => store.clear()).catch(() => {}),
      withStore(PROGRESS_DB, PROGRESS_STORE, 'chapterId', 'readwrite', (store) =>
        store.clear()
      ).catch(() => {})
    ])
  },

  downloadJson(name, content) {
    const blob = new Blob([content], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = name
    anchor.click()
    URL.revokeObjectURL(url)
  },

  showStorageUsage(element, fallback) {
    const target = element
    if (!target) return
    if (!navigator.storage || !navigator.storage.estimate) {
      target.textContent = fallback
      return
    }
    navigator.storage
      .estimate()
      .then((estimate) => {
        if (typeof estimate.usage !== 'number') {
          target.textContent = fallback
          return
        }
        target.textContent = (estimate.usage / (1024 * 1024)).toFixed(1) + ' MB'
      })
      .catch(() => {
        target.textContent = fallback
      })
  },

  setupOfflineBanner() {
    reader.setupOfflineBanner()
  }
}

window.chaeReader = reader
