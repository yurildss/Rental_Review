import { Link } from 'react-router'
import { usePageTitle } from './components'
import { t } from './texts'

export function WelcomePage() {
  usePageTitle()
  return (
    <>
      <div className="hero">
        <div>
          <h1>{t('site_headline')}</h1>
          <p>{t('description')}</p>
          <div className="actions">
            <Link className="button accent" to="/signup">{t('create_account')}</Link>
            <Link className="button onBlue" to="/login">{t('log_in')}</Link>
          </div>
        </div>
        <img src="/house.webp" alt="" width="720" height="720" />
      </div>
      <div className="features">
        {['site_read', 'site_share', 'site_airbnb'].map((name) => (
          <section key={name}>
            <h2>{t(name)}</h2>
            <p>{t(`${name}_hint`)}</p>
          </section>
        ))}
      </div>
    </>
  )
}
