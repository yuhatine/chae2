'use client';

import {useLocale, useTranslations} from 'next-intl';
import {usePathname, useRouter} from '@/i18n/navigation';
import {locales, type AppLocale} from '@/i18n/routing';
import {Select} from '@/components/ui/select';

export const localeNames: Record<AppLocale, string> = {
  'en-US': 'English',
  'id-ID': 'Bahasa Indonesia',
  'ja-JP': '日本語',
  'es-ES': 'Español'
};

export function LocaleSwitcher({compact = false, id}: {compact?: boolean; id?: string}) {
  const t = useTranslations('common');
  const locale = useLocale() as AppLocale;
  const pathname = usePathname();
  const router = useRouter();

  const onChange = (next: string) => {
    const query = typeof window === 'undefined' ? '' : window.location.search;
    const href = query ? `${pathname}${query}` : pathname;
    router.replace(href, {locale: next as AppLocale});
  };

  const select = (
    <Select
      id={id}
      value={locale}
      onChange={(event) => onChange(event.target.value)}
      aria-label={id ? undefined : t('language')}
      className={id || compact ? '' : 'min-h-9 w-auto min-w-32 text-sm'}
    >
      {locales.map((item) => (
        <option key={item} value={item}>
          {localeNames[item]}
        </option>
      ))}
    </Select>
  );

  if (id) return select;

  return (
    <label className={compact ? 'block' : 'flex items-center gap-2'}>
      <span className={compact ? 'mb-1 block text-sm text-muted-foreground' : 'sr-only'}>
        {t('language')}
      </span>
      {select}
    </label>
  );
}