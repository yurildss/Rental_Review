import { Link } from 'react-router'
import { EmptyState, usePageTitle } from './components'
import { ReviewList } from './ReviewList'
import { loadFavorites, loadFeed, loadWrittenBy } from './reviews'
import { t } from './texts'

export function FeedPage({ userId }: { userId: string }) {
  usePageTitle(t('latest_reviews'))
  return (
    <div className="page">
      <h1>{t('latest_reviews')}</h1>
      <p className="lead">{t('site_feed_hint')}</p>
      <ReviewList
        userId={userId}
        load={loadFeed}
        empty={
          <EmptyState inPage title={t('no_reviews')} hint={t('no_reviews_hint')}>
            <Link className="button" to="/new">{t('rate_your_stay')}</Link>
          </EmptyState>
        }
      />
    </div>
  )
}

export function FavoritesPage({ userId }: { userId: string }) {
  usePageTitle(t('favorites'))
  return (
    <div className="page">
      <h1>{t('favorites')}</h1>
      <p className="lead">{t('site_favorites_hint')}</p>
      <ReviewList
        userId={userId}
        load={() => loadFavorites(userId)}
        empty={
          <EmptyState inPage title={t('no_favorites')} hint={t('no_favorites_hint')}>
            <Link className="button" to="/">{t('latest_reviews')}</Link>
          </EmptyState>
        }
      />
    </div>
  )
}

export function MyReviewsPage({ userId }: { userId: string }) {
  usePageTitle(t('my_reviews'))
  return (
    <div className="page">
      <h1>{t('my_reviews')}</h1>
      <p className="lead">{t('site_my_reviews_hint')}</p>
      <ReviewList
        userId={userId}
        load={() => loadWrittenBy(userId)}
        empty={
          <EmptyState inPage title={t('no_own_reviews')} hint={t('site_new_review_hint')}>
            <Link className="button" to="/new">{t('rate_your_stay')}</Link>
          </EmptyState>
        }
      />
    </div>
  )
}
