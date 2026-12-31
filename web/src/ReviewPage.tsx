import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate, useParams } from 'react-router'
import { Avatar, EmptyState, Icon, Loading, Photos, RatingStars, Tags, usePageTitle } from './components'
import { addressText, periodText } from './labels'
import { onReviewChange } from './lists'
import { errorText, showMessage } from './messages'
import { airbnbListingUrl, type Comment, type Review } from './model'
import { ModerationMenu } from './ModerationMenu'
import { OwnerActions } from './OwnerActions'
import { LikeButton, reviewTarget, SaveButton } from './ReviewCard'
import { loadPublicReview, loadReview, sendComment } from './reviews'
import { ShareButton } from './ShareButton'
import { CONTACT, t } from './texts'

export function ReviewPage({ userId }: { userId?: string }) {
  const id = useParams().id!
  const { state, hash, pathname } = useLocation()
  const navigate = useNavigate()
  // undefined while loading, null when it does not exist
  const [review, setReview] = useState<Review | null>()
  const [error, setError] = useState('')
  usePageTitle(review?.title ?? t('review'))

  const load = useCallback(() => {
    let current = true
    setReview(undefined)
    setError('')
    ;(userId ? loadReview(id) : loadPublicReview(id)).then(
      (found) => current && setReview(found),
      (failure) => current && setError(errorText(failure)),
    )
    return () => void (current = false)
  }, [id, userId])
  useEffect(load, [load])
  useEffect(
    () => onReviewChange((change) => setReview((shown) => shown && change(shown))),
    [],
  )
  const loaded = Boolean(review)
  useEffect(() => {
    if (loaded && hash === '#comments') document.getElementById('comments')?.scrollIntoView()
  }, [loaded, hash])

  if (error) {
    return (
      <EmptyState title={t('site_load_failed')} hint={t(error)}>
        <button className="button" onClick={load}>{t('site_try_again')}</button>
      </EmptyState>
    )
  }
  if (review === undefined) return <Loading />
  // Deleted, or only for who has an account: visitors are not told which
  if (review === null && !userId) return <Navigate to="/login" replace state={{ from: pathname }} />
  if (review === null) {
    return (
      <EmptyState title={t('review_not_available')} hint={t('review_deleted_view')}>
        <Link className="button" to="/">{t('latest_reviews')}</Link>
      </EmptyState>
    )
  }

  const address = addressText(review.address)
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
        {t(state?.fromList ? 'back' : 'latest_reviews')}
      </Link>
      <article className="review">
        <Gallery urls={review.photos} />
        <div className="content">
          <Tags platform={review.platform} type={review.type} />
          <h1>{review.title}</h1>
          <p className="text">{review.review}</p>
          <div className="actionsRow">
            {userId && <LikeButton review={review} userId={userId} />}
            {userId && <SaveButton review={review} userId={userId} />}
            <ShareButton review={review} userId={userId} />
            {userId && (review.userId === userId ? (
              <OwnerActions review={review} onDeleted={() => navigate('/my-reviews', { replace: true })} />
            ) : (
              <ModerationMenu target={reviewTarget(review)} userId={userId} onBlocked={() => navigate('/', { replace: true })} />
            ))}
          </div>
        </div>
        <aside>
          <h2>{t('site_about_stay')}</h2>
          <dl>
            <dt>{t('site_rating')}</dt>
            <dd><RatingStars rating={review.rating} /></dd>
            {address && <><dt>{t('site_address')}</dt><dd>{address}</dd></>}
            {period && <><dt>{t('rental_period')}</dt><dd>{period}</dd></>}
          </dl>
          {listing && (
            <a className="button outlined" href={listing} target="_blank" rel="noreferrer">{t('view_on_airbnb')}</a>
          )}
        </aside>
        {userId ? (
          <div className="content" id="comments">
            <h2>{t('comments_count', review.comments.length)}</h2>
            {review.comments.length ? (
              <ul className="comments">
                {review.comments.map((comment, index) => (
                  <CommentItem key={index} reviewId={review.id} comment={comment} userId={userId} />
                ))}
              </ul>
            ) : (
              <p className="hint">{t('no_comments')}</p>
            )}
            <CommentForm reviewId={review.id} userId={userId} />
          </div>
        ) : (
          <VisitorNote review={review} />
        )}
      </article>
    </div>
  )
}

function VisitorNote({ review }: { review: Review }) {
  const { pathname } = useLocation()
  const subject = encodeURIComponent(`${t('report_review')}: ${review.id}`)
  return (
    <div className="content visitorNote">
      <h2>{t('site_visitor_comments')}</h2>
      <p className="hint">{t('site_visitor_comments_hint')}</p>
      <div className="actions">
        <Link className="button" to="/signup" state={{ from: pathname }}>{t('site_start')}</Link>
        <Link className="button outlined" to="/login" state={{ from: pathname }}>{t('log_in')}</Link>
      </div>
      <a href={`mailto:${CONTACT}?subject=${subject}`}>{t('report_review')}</a>
    </div>
  )
}

/** On wide screens up to three photos side by side; on a phone, one at a time. All of them open in full screen. */
function Gallery({ urls }: { urls: string[] }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [opened, setOpened] = useState<number>()
  useEffect(() => {
    if (opened !== undefined) dialog.current?.showModal()
  }, [opened])
  if (!urls.length) return null
  return (
    <>
      <div className="onPhone">
        <Photos urls={urls} onClick={() => setOpened(0)} />
      </div>
      <div className={`gallery with${Math.min(urls.length, 3)}`}>
        {urls.slice(0, 3).map((url, index) => (
          <button key={index} aria-label={t('site_open_photo', index + 1)} onClick={() => setOpened(index)}>
            <img src={url} alt={t('property_photo', index + 1, urls.length)} />
          </button>
        ))}
        {urls.length > 1 && (
          <button className="all" onClick={() => setOpened(0)}>
            <Icon name="photos" />
            {t('site_all_photos', urls.length)}
          </button>
        )}
      </div>
      {opened !== undefined && (
        <dialog ref={dialog} className="viewer" onClose={() => setOpened(undefined)} aria-label={t('photos')}>
          <Photos urls={urls} first={opened} />
          <button className="close" aria-label={t('close')} onClick={() => dialog.current?.close()}>
            <Icon name="close" />
          </button>
        </dialog>
      )}
    </>
  )
}

function CommentForm({ reviewId, userId }: { reviewId: string; userId: string }) {
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!text.trim() || sending) return
    setSending(true)
    try {
      await sendComment(reviewId, text.trim(), userId)
      setText('')
    } catch (error) {
      showMessage(t(errorText(error))) // The text stays, to try again
    } finally {
      setSending(false)
    }
  }
  return (
    <form className="commentForm" onSubmit={submit}>
      <textarea
        aria-label={t('write_comment')} placeholder={t('write_comment')} rows={2} maxLength={5000}
        value={text} onChange={(event) => setText(event.target.value)}
      />
      <button className="button" aria-label={t('send_comment')} disabled={!text.trim() || sending}>
        <Icon name="send" />
      </button>
    </form>
  )
}

function CommentItem({ reviewId, comment, userId }: { reviewId: string; comment: Comment; userId: string }) {
  const mine = comment.userId === userId
  const name = comment.userName || t('unnamed_user')
  return (
    <li>
      <Avatar name={comment.userName} />
      <div>
        <strong>{mine ? t('you') : name}</strong>
        <p>{comment.comment}</p>
      </div>
      {!mine && (
        <ModerationMenu
          target={{ reviewId, authorId: comment.userId, authorName: name, comment: comment.comment }}
          userId={userId}
        />
      )}
    </li>
  )
}
