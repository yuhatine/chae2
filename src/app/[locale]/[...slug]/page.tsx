import { notFound } from 'next/navigation'

// Any unmatched path inside a locale renders the localized not-found screen
// instead of Next's built-in, unstyled 404 page.
export default function CatchAllPage() {
  notFound()
}
