import type { User } from 'firebase/auth'
import { useEffect, useState, type ReactNode } from 'react'
import { deleteAccount, sendPasswordEmail } from './account'
import { PasswordField } from './AuthPages'
import { Avatar, Loading, usePageTitle } from './components'
import { Dialog } from './Dialog'
import { errorText, showMessage } from './messages'
import { loadBlocked, unblock } from './moderation'
import { t } from './texts'

export function SettingsPage({ user }: { user: User }) {
  usePageTitle(t('settings'))
  const [deleting, setDeleting] = useState(false)
  const [sending, setSending] = useState(false)
  const name = user.displayName || user.email || ''

  async function changePassword() {
    setSending(true)
    try {
      await sendPasswordEmail(user.email!)
      showMessage(t('password_reset_sent'))
    } catch (error) {
      showMessage(t(errorText(error)))
    } finally {
      setSending(false)
    }
  }
  return (
    <div className="page form">
      <h1>{t('settings')}</h1>
      <div className="person">
        <Avatar name={name} />
        <p>
          <strong>{name}</strong>
          <span className="hint">{user.email}</span>
        </p>
      </div>
      <Setting title={t('change_password')} hint={t('change_password_hint')}>
        <button className="button outlined" disabled={sending} onClick={changePassword}>{t('send_reset_link')}</button>
      </Setting>
      <Setting title={t('blocked_people')} hint={t('site_blocked_hint')}>
        <BlockedPeople userId={user.uid} />
      </Setting>
      <Setting title={t('delete_account')} hint={t('delete_account_hint')}>
        <button className="button outlined dangerText" onClick={() => setDeleting(true)}>{t('delete_account')}</button>
      </Setting>
      {deleting && <DeleteAccountDialog onClose={() => setDeleting(false)} />}
    </div>
  )
}

const Setting = ({ title, hint, children }: { title: string; hint: string; children: ReactNode }) => (
  <section>
    <div>
      <h2>{title}</h2>
      <p className="hint">{hint}</p>
    </div>
    <div>{children}</div>
  </section>
)

function BlockedPeople({ userId }: { userId: string }) {
  const [blocked, setBlocked] = useState<Record<string, string>>()
  const [error, setError] = useState('')
  useEffect(() => {
    let current = true
    loadBlocked().then(
      (found) => current && setBlocked(found),
      (failure) => current && setError(errorText(failure)),
    )
    return () => void (current = false)
  }, [])

  if (error) return <p className="error" role="alert">{t(error)}</p>
  if (!blocked) return <Loading />
  const people = Object.entries(blocked)
  if (!people.length) return <p>{t('nobody_blocked')}</p>
  return (
    <ul className="people">
      {people.map(([id, name]) => (
        <li key={id}>
          <span>{name}</span>
          <button
            className="button outlined small"
            aria-label={`${t('unblock')}: ${name}`}
            onClick={async () => {
              try {
                await unblock(userId, id)
                setBlocked((current) => Object.fromEntries(Object.entries(current ?? {}).filter(([other]) => other !== id)))
              } catch (failure) {
                showMessage(t(errorText(failure)))
              }
            }}
          >
            {t('unblock')}
          </button>
        </li>
      ))}
    </ul>
  )
}

function DeleteAccountDialog({ onClose }: { onClose: () => void }) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  async function confirm() {
    setError('')
    try {
      await deleteAccount(password)
      showMessage(t('account_deleted'))
    } catch (failure) {
      setError(errorText(failure))
    }
  }
  return (
    <Dialog
      title={t('delete_account_title')} action={t('delete_account')} danger incomplete={!password}
      onConfirm={confirm} onClose={onClose}
    >
      <p>{t('delete_account_explanation')}</p>
      <PasswordField
        name="confirmPassword" label="password" autoComplete="current-password"
        value={password} onChange={(event) => setPassword(event.target.value)}
      />
      <p className="error" role="alert">{error && t(error)}</p>
    </Dialog>
  )
}
