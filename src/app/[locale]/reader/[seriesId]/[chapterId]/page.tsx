import type { Metadata } from 'next'
import { notFound } from 'next/navigation'
import { getTranslations, setRequestLocale } from 'next-intl/server'
import { serverApi } from '@/lib/api/server'
import { ReaderScreen } from '@/components/reader/reader'
import { ErrorState } from '@/components/states/async-state'

interface ReaderPageProps {
  params: Promise<{ locale: string; seriesId: string; chapterId: string }>
}

export async function generateMetadata({ params }: ReaderPageProps): Promise<Metadata> {
  const { locale, chapterId } = await params
  const t = await getTranslations({ locale, namespace: 'reader' })
  const chapter = await serverApi.chapter(chapterId)
  if (!chapter.ok) {
    return { title: t('help') }
  }
  const label =
    chapter.data.number !== null && chapter.data.number !== undefined
      ? t('chapter', { number: String(chapter.data.number) })
      : t('chapterUntitled')
  return {
    title: chapter.data.title ? `${label} · ${chapter.data.title}` : label,
    robots: { index: false }
  }
}

export default async function ReaderPage({ params }: ReaderPageProps) {
  const { locale, seriesId, chapterId } = await params
  setRequestLocale(locale)
  const t = await getTranslations('reader')

  const [chapter, series] = await Promise.all([
    serverApi.chapter(chapterId),
    serverApi.detail(seriesId)
  ])

  if (!chapter.ok) {
    if (chapter.error.kind === 'not_found') notFound()
    return (
      <div className="container-content py-16">
        <ErrorState error={chapter.error} />
      </div>
    )
  }

  return (
    <ReaderScreen
      key={chapter.data.id}
      series={{ id: seriesId, title: series.ok ? series.data.title : t('chapterUntitled') }}
      chapter={chapter.data}
    />
  )
}
