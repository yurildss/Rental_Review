import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { Icon } from './components'
import { showMessage } from './messages'
import type { Review } from './model'
import { deleteReview } from './reviews'
import { t } from './texts'

/** Edit and delete, only for who wrote the review. */
export function OwnerActions({ review, onDeleted }: { review: Review; onDeleted?: () => void }) {
  const [asking, setAsking] = useState(false)
  return (
    <span className="owner">
      <Link className="action" to={`/review/${review.id}/edit`} aria-label={`${t('edit_review')}: ${review.title}`}>
        <Icon name="edit" />
      </Link>
      <button className="action" aria-label={`${t('delete_review')}: ${review.title}`} onClick={() => setAsking(true)}>
        <Icon name="delete" />
      </button>
      {asking && <DeleteDialog review={review} onDeleted={onDeleted} onClose={() => setAsking(false)} />}
    </span>
  )
}

interface DeleteDialogProps {
  review: Review
  onDeleted?: () => void
  onClose: () => void
}
function DeleteDialog({ review, onDeleted, onClose }: DeleteDialogProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [deleting, setDeleting] = useState(false)
  useEffect(() => {
    if (!dialog.current?.open) dialog.current?.showModal()
  }, [])
  async function confirm() {
    setDeleting(true)
    try {
      await deleteReview(review.id)
      showMessage(t('review_deleted'))
      onDeleted?.()
    } catch {
      showMessage(t('review_delete_failed'))
      setDeleting(false)
      onClose()
    }
  }
  return (
    <dialog ref={dialog} className="question" onClose={onClose} aria-labelledby="deleteTitle">
      <h2 id="deleteTitle">{t('delete_review_title')}</h2>
      <p>{t('delete_review_explanation', review.title)}</p>
      <div className="actions">
        <button className="button outlined" onClick={() => dialog.current?.close()}>{t('cancel')}</button>
        <button className="button danger" disabled={deleting} onClick={confirm}>
          {deleting ? <span className="spinner" role="img" aria-label={t('deleting_review')} /> : t('delete')}
        </button>
      </div>
    </dialog>
  )
}
