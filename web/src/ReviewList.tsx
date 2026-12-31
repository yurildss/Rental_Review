import type { QueryDocumentSnapshot } from 'firebase/firestore/lite'
import { useCallback, useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import { useLocation, useNavigationType } from 'react-router'
import { EmptyState, Loading } from './components'
import { applyChange, onReviewChange, savedList, saveList } from './lists'
import { errorText } from './messages'
import type { Review } from './model'
import { ReviewCard } from './ReviewCard'
import type { FeedPage } from './reviews'
import { t } from './texts'

interface ReviewListProps {
  /** Nobody when it is a visitor. */
  userId?: string
  /** Only the one of the first render is used: change the `key` to load something else. */
  load: (after: QueryDocumentSnapshot | null) => Promise<FeedPage>
  empty: ReactNode
  /** Shown above the reviews, once there are any. */
  toolbar?: (reviews: Review[]) => ReactNode
  filter?: (review: Review) => boolean
}

/** Grid of reviews that loads more while scrolling and comes back as it was left. */
export function ReviewList({ userId, load: firstLoad, empty, toolbar, filter }: ReviewListProps) {
  const { key } = useLocation()
  const goingBack = useNavigationType() === 'POP'
  const [restored] = useState(() => (goingBack ? savedList(key) : undefined))
  const [loadPage] = useState(() => firstLoad)
  const [{ reviews, next }, setPage] = useState<FeedPage>(restored ?? { reviews: [], next: null })
  const [status, setStatus] = useState<'loading' | 'ready' | 'failed'>(restored ? 'ready' : 'loading')
  const [error, setError] = useState('')
  const request = useRef(0)

  const load = useCallback(
    async (after: QueryDocumentSnapshot | null) => {
      const mine = ++request.current
      setStatus('loading')
      try {
        const page = await loadPage(after)
        if (mine !== request.current) return // A newer request replaced this one
        // Something published meanwhile can bring back a review already on the screen
        setPage((shown) => {
          const before = after ? shown.reviews : []
          const more = page.reviews.filter(({ id }) => !before.some((review) => review.id === id))
          return { reviews: [...before, ...more], next: page.next }
        })
        setStatus('ready')
      } catch (failure) {
        if (mine !== request.current) return
        setError(errorText(failure))
        setStatus('failed')
      }
    },
    [loadPage],
  )

  useEffect(() => {
    if (!restored) load(null)
    return () => void request.current++
  }, [load, restored])

  useEffect(
    () => onReviewChange((change) => setPage((page) => ({ ...page, reviews: applyChange(page.reviews, change) }))),
    [],
  )

  useLayoutEffect(() => {
    if (restored) window.scrollTo(0, restored.scroll)
  }, [restored])
  useLayoutEffect(
    () => () => {
      if (reviews.length) saveList(key, { reviews, next, scroll: window.scrollY })
    },
    [key, reviews, next],
  )

  // Loads the next page a little before the end of this one is reached
  const end = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (status !== 'ready' || !next || !end.current) return
    const observer = new IntersectionObserver(([entry]) => entry.isIntersecting && load(next), { rootMargin: '600px' })
    observer.observe(end.current)
    return () => observer.disconnect()
  }, [status, next, load])

  const tryAgain = <button className="button" onClick={() => load(next)}>{t('site_try_again')}</button>
  if (!reviews.length) {
    if (status === 'loading') return <Loading />
    if (status === 'failed') return <EmptyState inPage title={t('site_load_failed')} hint={t(error)}>{tryAgain}</EmptyState>
    return empty
  }
  return (
    <>
      {toolbar?.(reviews)}
      <div className="grid">
        {(filter ? reviews.filter(filter) : reviews).map((review) => (
          <ReviewCard key={review.id} review={review} userId={userId} />
        ))}
      </div>
      {status === 'loading' && <Loading />}
      {status === 'failed' && (
        <div className="failed" role="alert">
          <p>{t(error)}</p>
          {tryAgain}
        </div>
      )}
      <div ref={end} />
    </>
  )
}
