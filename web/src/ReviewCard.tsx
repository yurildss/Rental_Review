import { useRef, useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import { AddressLine, Icon, Photos, RatingStars, Tags } from './components'
import type { Review } from './model'
import type { ModerationTarget } from './moderation'
import { ModerationMenu } from './ModerationMenu'
import { OwnerActions } from './OwnerActions'
import { toggle } from './reviews'
import { t } from './texts'

interface ReviewProps {
  review: Review
  userId: string
}

/** Reviews do not have the name of their author. */
export const reviewTarget = ({ id, userId, title }: Review): ModerationTarget => ({
  reviewId: id, authorId: userId, authorName: t('review_author', title),
})

/** Summary of a review, shared by every list. */
export function ReviewCard({ review, userId }: { review: Review; userId?: string }) {
  const link = useRef<HTMLAnchorElement>(null)
  return (
    <article className="card">
      {/* Above the link, or a finger could not swipe the photos */}
      <Photos urls={review.photos} onClick={() => link.current?.click()} />
      <div className="body">
        <div className="rating">
          <Tags platform={review.platform} type={review.type} />
          <RatingStars rating={review.rating} />
        </div>
        <h2>
          <Link ref={link} to={`/review/${review.id}`} state={{ fromList: true }}>{review.title}</Link>
        </h2>
        <AddressLine address={review.address} />
        <p className="summary">{review.review}</p>
      </div>
      {userId && <CardActions review={review} userId={userId} />}
    </article>
  )
}

const CardActions = ({ review, userId }: ReviewProps) => (
  <div className="actionsRow">
    <LikeButton review={review} userId={userId} />
    <Link
      className="action"
      to={`/review/${review.id}#comments`}
      state={{ fromList: true }}
      aria-label={`${t('comments_count', review.comments.length)}: ${review.title}`}
    >
      <Icon name="comment" />
      {review.comments.length}
    </Link>
    <SaveButton review={review} userId={userId} />
    {review.userId === userId ? (
      <OwnerActions review={review} />
    ) : (
      <ModerationMenu target={reviewTarget(review)} userId={userId} />
    )}
  </div>
)

export function LikeButton(props: ReviewProps) {
  const { likesIds } = props.review
  return (
    <ToggleButton {...props} field="likesIds" label={t('like')}>
      <Icon name={likesIds.includes(props.userId) ? 'like' : 'likeOutline'} />
      {likesIds.length}
    </ToggleButton>
  )
}

export function SaveButton(props: ReviewProps) {
  const saved = props.review.favoriteIdsUsers.includes(props.userId)
  return (
    <ToggleButton {...props} field="favoriteIdsUsers" label={t('save')}>
      <Icon name={saved ? 'heart' : 'heartOutline'} />
      {t(saved ? 'saved' : 'save')}
    </ToggleButton>
  )
}

interface ToggleButtonProps extends ReviewProps {
  field: 'likesIds' | 'favoriteIdsUsers'
  label: string
  children: ReactNode
}
function ToggleButton({ review, userId, field, label, children }: ToggleButtonProps) {
  const [busy, setBusy] = useState(false)
  return (
    <button
      className="action"
      aria-label={`${label}: ${review.title}`}
      aria-pressed={review[field].includes(userId)}
      onClick={async () => {
        if (busy) return // Two at once could be saved in the wrong order
        setBusy(true)
        await toggle(review, field, userId)
        setBusy(false)
      }}
    >
      {children}
    </button>
  )
}
