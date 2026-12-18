import type { Metadata } from 'next'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { LibraryScreen } from '@/components/library/library-screen'

interface LibraryPageProps {
  params: Promise<{ locale: string }>
}

export async function generateMetadata({ params }: LibraryPageProps): Promise<Metadata> {
  const { locale } = await params
  const t = await getTranslations({ locale, namespace: 'library' })
  return { title: t('title'), description: t('description'), alternates: { canonical: './' } }
}

export default async function LibraryPage({ params }: LibraryPageProps) {
  const { locale } = await params
  setRequestLocale(locale)
  return (
    <div className="container-content py-8 sm:py-12">
      <LibraryScreen locale={locale} />
    </div>
  )
}
