'use client'

import { useId, useState } from 'react'
import { useTranslations } from 'next-intl'
import { useRouter } from '@/i18n/navigation'
import type { CatalogParams, FilterOptions, TaxonomyEntry } from '@/lib/api/contracts'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogClose,
  DialogTitle,
  DialogDescription,
  DialogHeader
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { FilterIcon } from '@/components/ui/icons'

interface CatalogFiltersProps {
  options: FilterOptions
  authors: TaxonomyEntry[]
  artists: TaxonomyEntry[]
  initial: CatalogParams
}

function buildSearchParams(formData: FormData): string {
  const params = new URLSearchParams()
  const add = (key: string, value: FormDataEntryValue | null) => {
    if (typeof value === 'string' && value.trim() !== '') {
      params.set(key, value.trim())
    }
  }
  add('q', formData.get('q'))
  add('type', formData.get('type'))
  add('status', formData.get('status'))
  add('format', formData.get('format'))
  add('subformat', formData.get('subformat'))
  add('genre', formData.get('genre'))
  add('theme', formData.get('theme'))
  add('author', formData.get('author'))
  add('artist', formData.get('artist'))
  add('min_chapters', formData.get('min_chapters'))
  const sort = formData.get('sort')
  if (typeof sort === 'string' && sort !== '') {
    params.set('sort', sort)
    const order = formData.get('sort_order')
    params.set(
      'sort_order',
      typeof order === 'string' && order !== '' ? order : sort === 'title' ? 'asc' : 'desc'
    )
  }
  return params.toString()
}

function FilterForm({
  options,
  authors,
  artists,
  initial,
  onDone
}: CatalogFiltersProps & { onDone?: () => void }) {
  const t = useTranslations('search')
  const router = useRouter()
  const baseId = useId()

  const sortLabels: Record<string, string> = {
    latest: t('sortLatest'),
    new_manga: t('sortNew'),
    popularity: t('sortPopular'),
    rating: t('sortRating'),
    title: t('sortTitleAsc')
  }

  const onSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const query = buildSearchParams(new FormData(event.currentTarget))
    router.push(query ? `/search?${query}` : '/search')
    onDone?.()
  }

  const clear = () => {
    router.push('/search')
    onDone?.()
  }

  const defaultOrder = initial.sortOrder ?? (initial.sort === 'title' ? 'asc' : 'desc')

  return (
    <form onSubmit={onSubmit} className="space-y-5" aria-label={t('filters')}>
      <div>
        <Label htmlFor={`${baseId}-q`}>{t('queryLabel')}</Label>
        <Input
          id={`${baseId}-q`}
          name="q"
          type="search"
          defaultValue={initial.q ?? ''}
          placeholder={t('queryPlaceholder')}
          maxLength={256}
          className="mt-1.5"
        />
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-1">
        <div>
          <Label htmlFor={`${baseId}-format`}>{t('format')}</Label>
          <Select
            id={`${baseId}-format`}
            name="format"
            defaultValue={initial.format ?? ''}
            className="mt-1.5"
          >
            <option value="">{t('all')}</option>
            {options.formats.map((format) => (
              <option key={format} value={format}>
                {format}
              </option>
            ))}
          </Select>
        </div>
        <div>
          <Label htmlFor={`${baseId}-status`}>{t('status')}</Label>
          <Select
            id={`${baseId}-status`}
            name="status"
            defaultValue={initial.status ?? ''}
            className="mt-1.5"
          >
            <option value="">{t('any')}</option>
            {options.statuses.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </Select>
        </div>
        <div>
          <Label htmlFor={`${baseId}-type`}>{t('type')}</Label>
          <Select
            id={`${baseId}-type`}
            name="type"
            defaultValue={initial.type ?? ''}
            className="mt-1.5"
          >
            <option value="">{t('any')}</option>
            {options.types.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </Select>
        </div>
        <div>
          <Label htmlFor={`${baseId}-min`}>{t('minChapters')}</Label>
          <Select
            id={`${baseId}-min`}
            name="min_chapters"
            defaultValue={initial.minChapters ? String(initial.minChapters) : ''}
            className="mt-1.5"
          >
            <option value="">{t('any')}</option>
            {options.minChapters.map((count) => (
              <option key={count} value={count}>
                {count}+
              </option>
            ))}
          </Select>
        </div>
        <div>
          <Label htmlFor={`${baseId}-sort`}>{t('sort')}</Label>
          <Select
            id={`${baseId}-sort`}
            name="sort"
            defaultValue={initial.sort ?? ''}
            className="mt-1.5"
          >
            <option value="">{sortLabels.latest}</option>
            {options.sorts.map((sort) => (
              <option key={sort.key} value={sort.key}>
                {sortLabels[sort.key] ?? sort.label}
              </option>
            ))}
          </Select>
        </div>
        <div>
          <Label htmlFor={`${baseId}-order`}>{t('sortOrder')}</Label>
          <Select
            id={`${baseId}-order`}
            name="sort_order"
            defaultValue={defaultOrder}
            className="mt-1.5"
          >
            <option value="desc">{t('desc')}</option>
            <option value="asc">{t('asc')}</option>
          </Select>
        </div>
      </div>

      <div>
        <Label htmlFor={`${baseId}-genre`}>{t('genre')}</Label>
        <Select
          id={`${baseId}-genre`}
          name="genre"
          defaultValue={initial.genre ?? ''}
          className="mt-1.5"
        >
          <option value="">{t('any')}</option>
          {options.genre.map((entry) => (
            <option key={entry.slug} value={entry.slug}>
              {entry.name}
            </option>
          ))}
        </Select>
      </div>

      <div>
        <Label htmlFor={`${baseId}-theme`}>{t('theme')}</Label>
        <Select
          id={`${baseId}-theme`}
          name="theme"
          defaultValue={initial.theme ?? ''}
          className="mt-1.5"
        >
          <option value="">{t('any')}</option>
          {options.theme.map((entry) => (
            <option key={entry.slug} value={entry.slug}>
              {entry.name}
            </option>
          ))}
        </Select>
      </div>

      <div>
        <Label htmlFor={`${baseId}-subformat`}>{t('subformat')}</Label>
        <Select
          id={`${baseId}-subformat`}
          name="subformat"
          defaultValue={initial.subformat ?? ''}
          className="mt-1.5"
        >
          <option value="">{t('any')}</option>
          {options.subformat.map((entry) => (
            <option key={entry.slug} value={entry.slug}>
              {entry.name}
            </option>
          ))}
        </Select>
      </div>

      {authors.length > 0 ? (
        <div>
          <Label htmlFor={`${baseId}-author`}>{t('author')}</Label>
          <Select
            id={`${baseId}-author`}
            name="author"
            defaultValue={initial.author ?? ''}
            className="mt-1.5"
          >
            <option value="">{t('any')}</option>
            {authors.map((entry) => (
              <option key={entry.slug} value={entry.slug}>
                {entry.name}
              </option>
            ))}
          </Select>
        </div>
      ) : null}

      {artists.length > 0 ? (
        <div>
          <Label htmlFor={`${baseId}-artist`}>{t('artist')}</Label>
          <Select
            id={`${baseId}-artist`}
            name="artist"
            defaultValue={initial.artist ?? ''}
            className="mt-1.5"
          >
            <option value="">{t('any')}</option>
            {artists.map((entry) => (
              <option key={entry.slug} value={entry.slug}>
                {entry.name}
              </option>
            ))}
          </Select>
        </div>
      ) : null}

      <div className="flex flex-wrap gap-2 pt-1">
        <Button type="submit">{t('applyFilters')}</Button>
        <Button type="button" variant="ghost" onClick={clear}>
          {t('clearFilters')}
        </Button>
      </div>
    </form>
  )
}

export function CatalogFilters(props: CatalogFiltersProps) {
  const t = useTranslations('search')
  const common = useTranslations('common')
  const [open, setOpen] = useState(false)

  return (
    <>
      <div className="lg:hidden">
        <Button variant="secondary" onClick={() => setOpen(true)} className="w-full sm:w-auto">
          <FilterIcon />
          {t('openFilters')}
        </Button>
      </div>
      <aside className="filter-panel hidden lg:block" aria-label={t('filters')}>
        <h2 className="font-display text-xl">{t('filters')}</h2>
        <div className="mt-4">
          <FilterForm {...props} />
        </div>
      </aside>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent closeLabel={common('close')} className="max-w-md">
          <DialogHeader>
            <DialogTitle>{t('filters')}</DialogTitle>
            <DialogDescription>{t('description')}</DialogDescription>
          </DialogHeader>
          <FilterForm {...props} onDone={() => setOpen(false)} />
          <DialogClose className="sr-only">{common('close')}</DialogClose>
        </DialogContent>
      </Dialog>
    </>
  )
}
