import { onAuthStateChanged, type User } from 'firebase/auth'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation, useNavigationType } from 'react-router'
import { logOut } from './account'
import { ForgotPasswordPage, LoginPage, SignUpPage } from './AuthPages'
import { Avatar, EmptyState, Icon, Loading, usePageTitle } from './components'
import { auth } from './firebase'
import { FavoritesPage, FeedPage, MyReviewsPage } from './FeedPage'
import { forgetLists } from './lists'
import { Menu } from './Menu'
import { errorText, onMessage, showMessage } from './messages'
import { EditReviewPage, NewReviewPage } from './ReviewFormPage'
import { ReviewPage } from './ReviewPage'
import { SearchPage } from './SearchPage'
import { SettingsPage } from './SettingsPage'
import { changeLanguage, CONTACT, language, sitePage, t } from './texts'
import { WelcomePage } from './WelcomePage'

export function App() {
  // undefined until Firebase knows whether somebody is logged in
  const [user, setUser] = useState<User | null>()
  useEffect(
    () =>
      onAuthStateChanged(auth, (found) => {
        forgetLists() // Visitors and each person see different reviews
        setUser(found)
      }),
    [],
  )
  const { pathname, key } = useLocation()
  const navigation = useNavigationType()
  const page = useRef(pathname)
  useEffect(() => {
    // Going back, each page decides where to be
    if (page.current !== pathname && navigation !== 'POP') window.scrollTo(0, 0)
    page.current = pathname
  }, [pathname, navigation])

  return (
    <>
      <Header user={user} />
      <main>
        {user === undefined ? (
          <Loading />
        ) : (
          <Routes>
            <Route path="/" element={user ? <FeedPage key={key} userId={user.uid} /> : <WelcomePage />} />
            <Route path="/login" element={<ForGuests user={user}><LoginPage /></ForGuests>} />
            <Route path="/signup" element={<ForGuests user={user}><SignUpPage /></ForGuests>} />
            <Route path="/reset-password" element={<ForGuests user={user}><ForgotPasswordPage /></ForGuests>} />
            <Route path="/review" element={<SharedReview />} />
            <Route path="/review/:id" element={<ReviewPage userId={user?.uid} />} />
            <Route path="/review/:id/edit" element={user ? <EditReviewPage userId={user.uid} /> : <ToLogin />} />
            <Route path="/new" element={user ? <NewReviewPage userId={user.uid} /> : <ToLogin />} />
            <Route path="/search" element={<SearchPage userId={user?.uid} />} />
            <Route path="/favorites" element={user ? <FavoritesPage key={key} userId={user.uid} /> : <ToLogin />} />
            <Route path="/my-reviews" element={user ? <MyReviewsPage key={key} userId={user.uid} /> : <ToLogin />} />
            {/* Not to the login, which makes no sense after deleting the account */}
            <Route path="/settings" element={user ? <SettingsPage user={user} /> : <Navigate to="/" replace />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        )}
      </main>
      <Footer />
      {user && <BottomBar />}
      <Message />
    </>
  )
}

/** Comes back to the page that was asked for after the login. */
function ToLogin() {
  const { pathname, search } = useLocation()
  return <Navigate to="/login" replace state={{ from: pathname + search }} />
}

function ForGuests({ user, children }: { user: User | null; children: ReactNode }) {
  const { state } = useLocation()
  return user ? <Navigate to={state?.from ?? '/'} replace /> : children
}

function Header({ user }: { user?: User | null }) {
  const name = user?.displayName || user?.email || ''
  return (
    <header className="top">
      <Brand />
      {user && (
        <nav>
          <span className="wideOnly">
            <NavLink to="/" end>{t('nav_home')}</NavLink>
            <NavLink to="/search">{t('search')}</NavLink>
            <NavLink to="/favorites">{t('favorites')}</NavLink>
            <Link className="button small" to="/new">
              <Icon name="add" />
              {t('nav_new_review')}
            </Link>
          </span>
          <Menu label={t('nav_profile')} icon={<Avatar name={name} />}>
            <strong>{name}</strong>
            {user.displayName && <span className="hint">{user.email}</span>}
            <Link to="/my-reviews">{t('my_reviews')}</Link>
            <Link to="/settings">{t('settings')}</Link>
            <button className="text" onClick={() => logOut().catch((error) => showMessage(t(errorText(error))))}>
              {t('log_out')}
            </button>
          </Menu>
        </nav>
      )}
      {user === null && (
        <nav>
          <span className="wideOnly">
            <Link to="/search">{t('search')}</Link>
            <Link to="/#how">{t('site_how_it_works')}</Link>
            <Link to="/#questions">{t('site_questions')}</Link>
          </span>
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

/** Navigation of the phones, as in the app. */
const BottomBar = () => (
  <nav className="bottomBar" aria-label={t('site_main_menu')}>
    <NavLink to="/" end><Icon name="home" />{t('nav_home')}</NavLink>
    <NavLink to="/search"><Icon name="search" />{t('search')}</NavLink>
    <NavLink to="/new"><Icon name="edit" />{t('nav_new_review')}</NavLink>
    <NavLink to="/favorites"><Icon name="heart" />{t('favorites')}</NavLink>
  </nav>
)

function Footer() {
  const other = language === 'pt' ? 'en' : 'pt'
  return (
    <footer>
      <div>
        <Brand />
        <p>{t('site_footer')}</p>
        <p className="credit">
          {t('data_credit_start')}{' '}
          <a href="https://github.com/dr5hn/countries-states-cities-database">Countries States Cities Database</a>
          {t('data_credit_license')}{' '}
          <a href="https://opendatacommons.org/licenses/odbl/1-0/">Open Database License (ODbL)</a>.
        </p>
      </div>
      <nav>
        <a href={sitePage('privacy.html')}>{t('site_privacy')}</a>
        <a href={sitePage('terms.html')}>{t('terms_of_use')}</a>
        <a href={sitePage('delete-account.html')}>{t('delete_account')}</a>
        <a href={`mailto:${CONTACT}`}>{t('site_contact')}</a>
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

/** The address of the share button. */
function SharedReview() {
  const id = new URLSearchParams(useLocation().search).get('id')
  return id ? <Navigate to={`/review/${encodeURIComponent(id)}`} replace /> : <NotFoundPage />
}

function NotFoundPage() {
  usePageTitle(t('site_page_not_found'))
  return <EmptyState title={t('site_page_not_found')} hint={t('site_page_not_found_hint')} />
}
