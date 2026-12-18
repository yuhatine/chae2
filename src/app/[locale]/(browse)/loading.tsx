import { SeriesGridSkeleton, Skeleton } from '@/components/states/skeletons'

export default function BrowseLoading() {
  return (
    <div className="container-content space-y-10 py-10" aria-busy="true">
      <div>
        <Skeleton className="h-10 w-56" />
        <Skeleton className="mt-3 h-4 w-80 max-w-full" />
      </div>
      <SeriesGridSkeleton count={6} />
    </div>
  )
}
