import { onAuthStateChanged, type User } from 'firebase/auth'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation, useNavigationType } from 'react-router'
import { logOut } from './account'
import { ForgotPasswordPage, LoginPage, SignUpPage } from './AuthPages'
import { Avatar, EmptyState, Loading, usePageTitle } from './components'
import { auth } from './firebase'
import { FeedPage } from './FeedPage'
import { errorText, onMessage, showMessage } from './messages'
import { ReviewPage } from './ReviewPage'
import { changeLanguage, language, sitePage, t } from './texts'
import { WelcomePage } from './WelcomePage'

export function App() {
  // undefined until Firebase knows whether somebody is logged in
  const [user, setUser] = useState<User | null>()
  useEffect(() => onAuthStateChanged(auth, setUser), [])
  const { pathname } = useLocation()
  const navigation = useNavigationType()
  useEffect(() => {
    // Going back, each page decides where to be
    if (navigation !== 'POP') window.scrollTo(0, 0)
  }, [pathname, navigation])

  return (
    <>
      <Header user={user} />
      <main>
        {user === undefined ? (
          <Loading />
        ) : (
          <Routes>
            <Route path="/" element={user ? <FeedPage key={user.uid} userId={user.uid} /> : <WelcomePage />} />
            <Route path="/login" element={<ForGuests user={user}><LoginPage /></ForGuests>} />
            <Route path="/signup" element={<ForGuests user={user}><SignUpPage /></ForGuests>} />
            <Route path="/reset-password" element={<ForGuests user={user}><ForgotPasswordPage /></ForGuests>} />
            <Route path="/review/:id" element={user ? <ReviewPage userId={user.uid} /> : <ToLogin />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        )}
      </main>
      <Footer />
      <Message />
    </>
  )
}

/** Comes back to the page that was asked for after the login. */
function ToLogin() {
  const { pathname } = useLocation()
  return <Navigate to="/login" replace state={{ from: pathname }} />
}

function ForGuests({ user, children }: { user: User | null; children: ReactNode }) {
  const { state } = useLocation()
  return user ? <Navigate to={state?.from ?? '/'} replace /> : children
}

function Header({ user }: { user?: User | null }) {
  const menu = useRef<HTMLDetailsElement>(null)
  // The browser only closes it with its own button
  useEffect(() => {
    const close = (event: Event) => {
      const outside = event instanceof KeyboardEvent ? event.key === 'Escape' : !menu.current?.contains(event.target as Node)
      if (outside && menu.current) menu.current.open = false
    }
    document.addEventListener('click', close)
    document.addEventListener('keydown', close)
    return () => {
      document.removeEventListener('click', close)
      document.removeEventListener('keydown', close)
    }
  }, [])
  const name = user?.displayName || user?.email || ''
  return (
    <header className="top">
      <Brand />
      {user && (
        <nav>
          <NavLink to="/" end>{t('nav_home')}</NavLink>
          <details className="menu" ref={menu}>
            <summary aria-label={t('nav_profile')}><Avatar name={name} /></summary>
            <div>
              <strong>{name}</strong>
              {user.displayName && <span className="hint">{user.email}</span>}
              <button className="text" onClick={() => logOut().catch((error) => showMessage(t(errorText(error))))}>
                {t('log_out')}
              </button>
            </div>
          </details>
        </nav>
      )}
      {user === null && (
        <nav>
          <Link to="/login">{t('log_in')}</Link>
          <Link className="button small" to="/signup">{t('create_account')}</Link>
        </nav>
      )}
    </header>
  )
}

const Brand = () => (
  <Link className="brand" to="/">
    <img src="/icon.png" alt="" width="36" height="36" />
    {t('app_name')}
  </Link>
)

function Footer() {
  const other = language === 'pt' ? 'en' : 'pt'
  return (
    <footer>
      <div>
        <Brand />
        <p>{t('site_footer')}</p>
      </div>
      <nav>
        <a href={sitePage('privacy.html')}>{t('site_privacy')}</a>
        <a href={sitePage('terms.html')}>{t('terms_of_use')}</a>
        <a href={sitePage('delete-account.html')}>{t('delete_account')}</a>
        <button className="text" lang={other} onClick={() => changeLanguage(other)}>
          {other === 'pt' ? 'Português' : 'English'}
        </button>
      </nav>
    </footer>
  )
}

function Message() {
  const [message, setMessage] = useState<{ text: string }>()
  useEffect(() => onMessage((text) => setMessage({ text })), [])
  useEffect(() => {
    const timer = setTimeout(() => setMessage(undefined), 6000)
    return () => clearTimeout(timer)
  }, [message])
  return (
    <div className="message" role="status">
      {message && <p>{message.text}</p>}
    </div>
  )
}

function NotFoundPage() {
  usePageTitle(t('site_page_not_found'))
  return <EmptyState title={t('site_page_not_found')} hint={t('site_page_not_found_hint')} />
}
