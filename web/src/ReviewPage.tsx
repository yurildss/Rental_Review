import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { AddressLine, EmptyState, Icon, Loading, Photos, RatingStars, Tags, usePageTitle } from './components'
import { periodText } from './labels'
import { errorText } from './messages'
import { airbnbListingUrl, type Comment, type Review } from './model'
import { Counts } from './ReviewCard'
import { loadReview } from './reviews'
import { t } from './texts'

export function ReviewPage({ userId }: { userId: string }) {
  const id = useParams().id!
  const { state } = useLocation()
  const navigate = useNavigate()
  // undefined while loading, null when it does not exist
  const [review, setReview] = useState<Review | null>()
  const [error, setError] = useState('')
  usePageTitle(review?.title ?? t('review'))

  const load = useCallback(() => {
    let current = true
    setReview(undefined)
    setError('')
    loadReview(id).then(
      (found) => current && setReview(found),
      (failure) => current && setError(errorText(failure)),
    )
    return () => void (current = false)
  }, [id])
  useEffect(load, [load])

  if (error) {
    return (
      <EmptyState title={t('site_load_failed')} hint={t(error)}>
        <button className="button" onClick={load}>{t('site_try_again')}</button>
      </EmptyState>
    )
  }
  if (review === undefined) return <Loading />
  if (review === null) {
    return (
      <EmptyState title={t('review_not_available')} hint={t('review_deleted_view')}>
        <Link className="button" to="/">{t('latest_reviews')}</Link>
      </EmptyState>
    )
  }

  const period = periodText(review.startDate, review.endDate)
  // Checked again: what is saved may not come from the app
  const listing = airbnbListingUrl(review.listingUrl)
  return (
    <div className="page">
      <Link
        className="back"
        to="/"
        onClick={(event) => {
          if (!state?.fromList) return
          event.preventDefault()
          navigate(-1) // To the same place in the list
        }}
      >
        <Icon name="back" />
        {t('latest_reviews')}
      </Link>
      <article className="review">
        <Photos urls={review.photos} />
        <div>
          <h1>{review.title}</h1>
          <div className="rating">
            <RatingStars rating={review.rating} />
            <Tags platform={review.platform} type={review.type} />
          </div>
          <AddressLine address={review.address} />
          {period && (
            <p className="line">
              <Icon name="date" label={t('rental_period')} />
              <span>{period}</span>
            </p>
          )}
          <p className="text">{review.review}</p>
          {listing && (
            <a className="button outlined" href={listing} target="_blank" rel="noreferrer">{t('view_on_airbnb')}</a>
          )}
          <Counts review={review} userId={userId} />
          <h2>{t('comments_count', review.comments.length)}</h2>
          {review.comments.length ? (
            <ul className="comments">
              {review.comments.map((comment, index) => (
                <CommentItem key={index} comment={comment} mine={comment.userId === userId} />
              ))}
            </ul>
          ) : (
            <p className="hint">{t('no_comments')}</p>
          )}
        </div>
      </article>
    </div>
  )
}

const CommentItem = ({ comment, mine }: { comment: Comment; mine: boolean }) => (
  <li>
    <span className="avatar"><Icon name="person" /></span>
    <div>
      <strong>{mine ? t('you') : comment.userName || t('unnamed_user')}</strong>
      <p>{comment.comment}</p>
    </div>
  </li>
)
