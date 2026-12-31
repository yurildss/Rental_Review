import { useState, type FormEvent, type InputHTMLAttributes, type ReactNode } from 'react'
import { Link, useLocation } from 'react-router'
import { logIn, register, sendPasswordEmail } from './account'
import { usePageTitle } from './components'
import { errorText, showMessage } from './messages'
import { isValidEmail, isValidPassword } from './model'
import { Street } from './Street'
import { sitePage, t } from './texts'

/** City of the search that asked for the login. */
const searchedCity = (from = '') => (from.startsWith('/search?') ? new URLSearchParams(from.split('?')[1]).get('city') : null)

export function LoginPage() {
  const { state } = useLocation()
  const city = searchedCity(state?.from)
  return (
    <AuthForm
      title="welcome_back"
      hint={city ? t('site_log_in_for_city', city) : t('log_in_hint')}
      action="log_in"
      onSubmit={async (values) => {
        const email = values.email.trim()
        if (!email) return 'email_error'
        if (!values.password) return 'password_error'
        await logIn(email, values.password)
      }}
      links={
        <>
          <Link to="/reset-password">{t('forgot_password')}</Link>
          <Link className="button outlined" to="/signup" state={state}>{t('create_account')}</Link>
        </>
      }
    >
      <Field name="email" label="email" type="email" autoComplete="email" />
      <PasswordField name="password" label="password" autoComplete="current-password" />
    </AuthForm>
  )
}

export function SignUpPage() {
  const { state } = useLocation()
  const city = searchedCity(state?.from)
  return (
    <AuthForm
      title="create_account_title"
      hint={city ? t('site_account_for_city', city) : t(state?.from === '/new' ? 'site_account_to_publish' : 'create_account_hint')}
      action="sign_up"
      onSubmit={async (values) => {
        const [name, email] = [values.name.trim(), values.email.trim()]
        if (!name) return 'name_error'
        if (!isValidEmail(email)) return 'email_error'
        if (!isValidPassword(values.password)) return 'password_error'
        if (values.password !== values.repeat) return 'password_match_error'
        if (!values.terms) return 'terms_error'
        await register(name, email, values.password)
        showMessage(t('sign_up_success'))
      }}
      links={<Link to="/login" state={state}>{t('have_account')}</Link>}
    >
      <Field name="name" label="name" autoComplete="name" maxLength={100} />
      <Field name="email" label="email" type="email" autoComplete="email" />
      <PasswordField name="password" label="password" autoComplete="new-password" describedBy="passwordRules" />
      <PasswordField name="repeat" label="repeat_password" autoComplete="new-password" />
      <p className="hint" id="passwordRules">{t('password_rules')}</p>
      <div className="terms">
        <input type="checkbox" name="terms" aria-label={t('accept_terms')} aria-describedby="termsText" />
        <span id="termsText">
          {t('agree_start')} <a href={sitePage('terms.html')} target="_blank">{t('terms_of_use')}</a>{' '}
          {t('agree_and')} <a href={sitePage('privacy.html')} target="_blank">{t('privacy_policy')}</a>
        </span>
      </div>
    </AuthForm>
  )
}

export function ForgotPasswordPage() {
  return (
    <AuthForm
      title="reset_password"
      hint={t('reset_password_hint')}
      action="send_reset_link"
      onSubmit={async (values) => {
        const email = values.email.trim()
        if (!email) return 'email_error'
        await sendPasswordEmail(email)
        showMessage(t('password_reset_sent'))
      }}
      links={<Link to="/login">{t('back_to_login')}</Link>}
    >
      <Field name="email" label="email" type="email" autoComplete="email" />
    </AuthForm>
  )
}

interface AuthFormProps {
  title: string
  /** Already in the language of the visitor. */
  hint: string
  action: string
  /** Answers with the name of the error to show, if any. */
  onSubmit: (values: Record<string, string>) => Promise<string | void>
  links: ReactNode
  children: ReactNode
}

function AuthForm({ title, hint, action, onSubmit, links, children }: AuthFormProps) {
  usePageTitle(t(title))
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget)) as Record<string, string>
    setError('')
    setSending(true)
    try {
      setError((await onSubmit(values)) ?? '')
    } catch (failure) {
      setError(errorText(failure))
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="split">
      {/* noValidate: the messages of the browser would come in its own language */}
      <form className="auth" onSubmit={submit} noValidate>
        <h1>{t(title)}</h1>
        <p className="hint">{hint}</p>
        {children}
        <p className="error" role="alert">{error && t(error)}</p>
        <button className="button" disabled={sending}>
          {sending ? <span className="spinner" role="img" aria-label={t('site_loading')} /> : t(action)}
        </button>
        {links}
      </form>
      <div className="scene">
        <p>{t('site_headline')}</p>
        <Street />
      </div>
    </div>
  )
}

type FieldProps = InputHTMLAttributes<HTMLInputElement> & { name: string; label: string }

const Field = ({ label, ...input }: FieldProps) => (
  <label className="field">
    {t(label)}
    <input {...input} />
  </label>
)

export function PasswordField({ label, describedBy, ...input }: FieldProps & { describedBy?: string }) {
  const [visible, setVisible] = useState(false)
  return (
    <div className="field">
      <label htmlFor={input.name}>{t(label)}</label>
      <span className="password">
        <input {...input} id={input.name} type={visible ? 'text' : 'password'} aria-describedby={describedBy} />
        <button type="button" className="text" aria-controls={input.name} onClick={() => setVisible(!visible)}>
          {t(visible ? 'hide' : 'show')}
        </button>
      </span>
    </div>
  )
}
