'use client'

import { useState } from 'react'
import { resolveImageUrl } from '@/lib/api/image'
import { cn } from '@/lib/utils'

interface CoverImageProps {
  src?: string | null
  title: string
  alt: string
  priority?: boolean
  className?: string
  sizes?: string
}

export function CoverImage({
  src,
  title,
  alt,
  priority = false,
  className,
  sizes
}: CoverImageProps) {
  const [failed, setFailed] = useState(false)
  const url = resolveImageUrl(src)

  if (!url || failed) {
    return (
      <span className={cn('cover-placeholder', className)} aria-hidden={alt === ''}>
        {title}
      </span>
    )
  }

  return (
    // Images are served by the API image proxy and intentionally use plain img
    // elements so no optimizer rewrites or caches them.
    <img
      src={url}
      alt={alt}
      width={400}
      height={600}
      sizes={sizes}
      loading={priority ? 'eager' : 'lazy'}
      fetchPriority={priority ? 'high' : 'auto'}
      decoding="async"
      onError={() => setFailed(true)}
      className={cn('cover-image', className)}
    />
  )
}
