import { getTranslations } from 'next-intl/server'
import { Link } from '@/i18n/navigation'

export async function SiteFooter() {
  const t = await getTranslations('library')
  const settings = await getTranslations('settings')

  return (
    <footer className="site-footer border-t border-border">
      <div className="container-content flex flex-col gap-2 py-6 text-sm text-muted-foreground sm:flex-row sm:items-center sm:justify-between">
        <p>{t('storageLocal')}</p>
        <Link href="/settings" className="text-foreground underline-offset-4 hover:underline">
          {settings('title')}
        </Link>
      </div>
    </footer>
  )
}
