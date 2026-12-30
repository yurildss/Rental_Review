import type { QueryDocumentSnapshot } from 'firebase/firestore/lite'
import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { useNavigationType } from 'react-router'
import { EmptyState, Loading, usePageTitle } from './components'
import { errorText } from './messages'
import type { Review } from './model'
import { ReviewCard } from './ReviewCard'
import { loadFeed } from './reviews'
import { t } from './texts'

interface Feed {
  reviews: Review[]
  next: QueryDocumentSnapshot | null
}

/** The feed as it was left, to come back to the same place after reading a review. */
let left: (Feed & { userId: string; scroll: number }) | undefined

export function FeedPage({ userId }: { userId: string }) {
  usePageTitle(t('latest_reviews'))
  const goingBack = useNavigationType() === 'POP'
  const [restored] = useState(() => (goingBack && left?.userId === userId ? left : undefined))
  const [{ reviews, next }, setFeed] = useState<Feed>(restored ?? { reviews: [], next: null })
  const [status, setStatus] = useState<'loading' | 'ready' | 'failed'>(restored ? 'ready' : 'loading')
  const [error, setError] = useState('')
  const request = useRef(0)

  const load = useCallback(async (after: QueryDocumentSnapshot | null) => {
    const mine = ++request.current
    setStatus('loading')
    try {
      const page = await loadFeed(after)
      if (mine !== request.current) return // A newer request replaced this one
      // Something published meanwhile can bring back a review already on the screen
      setFeed((shown) => {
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
  }, [])

  useEffect(() => {
    if (!restored) load(null)
    return () => void request.current++
  }, [load, restored])

  useLayoutEffect(() => {
    if (restored) window.scrollTo(0, restored.scroll)
  }, [restored])
  useLayoutEffect(
    () => () => {
      if (reviews.length) left = { userId, reviews, next, scroll: window.scrollY }
    },
    [userId, reviews, next],
  )

  // Loads the next page a little before the end of this one is reached
  const end = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (status !== 'ready' || !next) return
    const observer = new IntersectionObserver(([entry]) => entry.isIntersecting && load(next), { rootMargin: '600px' })
    observer.observe(end.current!)
    return () => observer.disconnect()
  }, [status, next, load])

  const failed = status === 'failed' && (
    <div className="failed" role="alert">
      <p>{t(error)}</p>
      <button className="button" onClick={() => load(next)}>{t('site_try_again')}</button>
    </div>
  )
  if (!reviews.length) {
    if (status === 'loading') return <Loading />
    if (failed) return <EmptyState title={t('site_load_failed')} hint={t(error)}>
      <button className="button" onClick={() => load(null)}>{t('site_try_again')}</button>
    </EmptyState>
    return (
      <EmptyState title={t('no_reviews')} hint={t('no_reviews_hint')}>
        <button className="button" onClick={() => load(null)}>{t('refresh')}</button>
      </EmptyState>
    )
  }
  return (
    <div className="page">
      <h1>{t('latest_reviews')}</h1>
      <p className="lead">{t('site_feed_hint')}</p>
      <div className="grid">
        {reviews.map((review) => (
          <ReviewCard key={review.id} review={review} userId={userId} />
        ))}
      </div>
      {status === 'loading' && <Loading />}
      {failed}
      <div ref={end} />
    </div>
  )
}
