import { Link } from 'react-router'
import { Icon, usePageTitle } from './components'
import { Street } from './Street'
import { t } from './texts'

const FEATURES = [
  ['site_read', 'search'],
  ['site_share', 'edit'],
  ['site_airbnb', 'home'],
] as const

export function WelcomePage() {
  usePageTitle()
  return (
    <>
      <div className="hero">
        <div>
          <h1>{t('site_headline')}</h1>
          <p>{t('site_subtitle')}</p>
          <div className="actions">
            <Link className="button accent" to="/signup">{t('site_start')}</Link>
            <Link className="button onBlue" to="/login">{t('site_have_account')}</Link>
          </div>
        </div>
        <Street />
      </div>
      <div className="features">
        <h2>{t('site_how')}</h2>
        {FEATURES.map(([name, icon]) => (
          <section key={name}>
            <span className="badge"><Icon name={icon} /></span>
            <h3>{t(name)}</h3>
            <p>{t(`${name}_hint`)}</p>
          </section>
        ))}
      </div>
    </>
  )
}
