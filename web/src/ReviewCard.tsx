import { useRef } from 'react'
import { Link } from 'react-router'
import { AddressLine, Icon, Photos, RatingStars, Tags } from './components'
import type { Review } from './model'
import { t } from './texts'

/** Summary of a review, shared by every list. */
export function ReviewCard({ review, userId }: { review: Review; userId: string }) {
  const link = useRef<HTMLAnchorElement>(null)
  return (
    <article className="card">
      {/* Above the link, or a finger could not swipe the photos */}
      <Photos urls={review.photos} onClick={() => link.current?.click()} />
      <div className="body">
        <div className="rating">
          <RatingStars rating={review.rating} />
          <Tags platform={review.platform} type={review.type} />
        </div>
        <h2>
          <Link ref={link} to={`/review/${review.id}`} state={{ fromList: true }}>{review.title}</Link>
        </h2>
        <AddressLine address={review.address} />
        <p className="summary">{review.review}</p>
      </div>
      <Counts review={review} userId={userId} />
    </article>
  )
}

export const Counts = ({ review, userId }: { review: Review; userId: string }) => (
  <div className="counts">
    <span className={review.likesIds.includes(userId) ? 'mine' : undefined}>
      <Icon name="like" label={t('like')} />
      {review.likesIds.length}
    </span>
    <span>
      <Icon name="comment" label={t('comments')} />
      {review.comments.length}
    </span>
  </div>
)
