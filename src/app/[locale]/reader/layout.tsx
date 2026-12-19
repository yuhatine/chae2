import type { ReactNode } from 'react'

export default function ReaderLayout({ children }: { children: ReactNode }) {
  return <main id="main">{children}</main>
}
