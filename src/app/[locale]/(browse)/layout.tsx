import type { ReactNode } from 'react'
import { SiteHeader } from '@/components/shell/site-header'
import { SiteFooter } from '@/components/shell/site-footer'

export default function BrowseLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <SiteHeader />
      <main id="main">{children}</main>
      <SiteFooter />
    </>
  )
}
