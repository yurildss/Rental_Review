import { useState } from 'react'
import { Link } from 'react-router'
import { Icon } from './components'
import { Dialog } from './Dialog'
import { showMessage } from './messages'
import type { Review } from './model'
import { deleteReview } from './reviews'
import { t } from './texts'

/** Edit and delete, only for who wrote the review. */
export function OwnerActions({ review, onDeleted }: { review: Review; onDeleted?: () => void }) {
  const [asking, setAsking] = useState(false)
  async function confirm() {
    try {
      await deleteReview(review.id)
      showMessage(t('review_deleted'))
      onDeleted?.()
    } catch {
      showMessage(t('review_delete_failed'))
    }
  }
  return (
    <span className="atEnd">
      <Link className="action" to={`/review/${review.id}/edit`} aria-label={`${t('edit_review')}: ${review.title}`}>
        <Icon name="edit" />
      </Link>
      <button className="action" aria-label={`${t('delete_review')}: ${review.title}`} onClick={() => setAsking(true)}>
        <Icon name="delete" />
      </button>
      {asking && (
        <Dialog title={t('delete_review_title')} action={t('delete')} danger onConfirm={confirm} onClose={() => setAsking(false)}>
          <p>{t('delete_review_explanation', review.title)}</p>
        </Dialog>
      )}
    </span>
  )
}
