// Deterministic comic API fixture server for visual regression tests.
// Serves the same envelope and paths as the real API using e2e/fixtures/visual.mjs.
import { createServer } from 'node:http'
import { apiFixture, coverSvg } from '../e2e/fixtures/visual.mjs'

const port = Number(process.argv[2] ?? 8099)

createServer((req, res) => {
  const url = new URL(req.url ?? '/', `http://127.0.0.1:${port}`)
  if (url.pathname.startsWith('/cdn-img/proxy/')) {
    res.writeHead(200, { 'content-type': 'image/svg+xml' })
    res.end(coverSvg(url.pathname.split('/').pop() ?? 'A'))
    return
  }
  res.writeHead(200, { 'content-type': 'application/json' })
  res.end(JSON.stringify({ ok: true, data: apiFixture(url.pathname) }))
}).listen(port, '127.0.0.1', () => {
  console.log(`fixture api listening on http://127.0.0.1:${port}`)
})
