import { getTranslations } from 'next-intl/server'

export default async function ReaderLoading() {
  const t = await getTranslations('reader')
  return (
    <div className="container-content py-16" aria-busy="true">
      <p role="status" className="text-sm text-muted-foreground">
        {t('loading')}
      </p>
      <div className="mx-auto mt-6 w-full max-w-2xl space-y-2">
        <div className="skeleton aspect-[3/4] w-full" />
        <div className="skeleton aspect-[3/4] w-full" />
      </div>
    </div>
  )
}
