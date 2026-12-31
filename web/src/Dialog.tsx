import { useEffect, useId, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { t } from './texts'

interface DialogProps {
  title: string
  action: string
  danger?: boolean
  /** The action cannot be used yet. */
  incomplete?: boolean
  /** The dialog only closes when it works, so that it can be tried again. */
  onConfirm: () => Promise<void>
  onClose: () => void
  children: ReactNode
}

/** Question over the page, to be placed only while it is asked. */
export function Dialog({ title, action, danger, incomplete, onConfirm, onClose, children }: DialogProps) {
  const id = useId()
  const dialog = useRef<HTMLDialogElement>(null)
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    if (!dialog.current?.open) dialog.current?.showModal()
  }, [])

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (busy || incomplete) return
    setBusy(true)
    try {
      await onConfirm()
    } finally {
      setBusy(false)
    }
  }
  return (
    <dialog
      ref={dialog}
      className="question"
      aria-labelledby={id}
      onClose={onClose}
      onCancel={(event) => busy && event.preventDefault()}
    >
      <form onSubmit={submit}>
        <h2 id={id}>{title}</h2>
        {children}
        <div className="actions">
          <button type="button" className="button outlined" disabled={busy} onClick={onClose}>{t('cancel')}</button>
          <button className={danger ? 'button danger' : 'button'} disabled={busy || incomplete}>
            {busy ? <span className="spinner" role="img" aria-label={t('site_loading')} /> : action}
          </button>
        </div>
      </form>
    </dialog>
  )
}
