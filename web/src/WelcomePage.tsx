import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { AddressLine, Icon, RatingStars, Tags, usePageTitle } from './components'
import type { Location } from './form'
import { periodText } from './labels'
import { LocationFields } from './LocationFields'
import type { Review } from './model'
import { ReviewCard } from './ReviewCard'
import { loadPublicLatest } from './reviews'
import { searchPath } from './SearchPage'
import { Street } from './Street'
import { language, sitePage, t } from './texts'

const BRAZIL = { name: 'Brazil', iso2: 'BR', iso3: 'BRA' }
const CITIES = [
  ['SP', 'São Paulo'], ['RJ', 'Rio de Janeiro'], ['MG', 'Belo Horizonte'], ['PR', 'Curitiba'], ['SC', 'Florianópolis'], ['PE', 'Recife'],
]
const EXAMPLE_ADDRESS = {
  street: 'Rua dos Exemplos', number: '120', zip: '', countryCode: 'BR',
  city: { id: 0, name: 'Curitiba' }, state: { countryCode: 'BR', name: 'Paraná', iso2: 'PR' }, country: BRAZIL,
}
const NUMBERS = [1, 2, 3] as const

/** What visitors see before the login. */
export function WelcomePage() {
  usePageTitle()
  const { hash, key } = useLocation()
  useEffect(() => {
    if (!hash) return
    // After App goes to the top of the new page
    const frame = requestAnimationFrame(() => document.getElementById(hash.slice(1))?.scrollIntoView())
    return () => cancelAnimationFrame(frame)
  }, [hash, key])

  return (
    <>
      <div className="hero">
        <div className="heroText">
          <h1>{t('site_headline')}</h1>
          <p>{t('site_subtitle')}</p>
        </div>
        <CitySearch />
        <ExampleReview />
      </div>

      <LatestReviews />

      <section className="band compare">
        <div>
          <h2>{t('site_how')}</h2>
          <p className="hint">{t('site_compare_hint')}</p>
        </div>
        <table>
          <thead>
            <tr><th scope="col">{t('site_listing_says')}</th><th scope="col">{t('site_resident_says')}</th></tr>
          </thead>
          <tbody>
            {NUMBERS.map((row) => (
              <tr key={row}><td>{t(`site_listing_${row}`)}</td><td>{t(`site_resident_${row}`)}</td></tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className="band muted" id="how">
        <h2>{t('site_how_it_works')}</h2>
        <div className="paths">
          <Steps name="renter">
            <Link className="button outlined" to="/search">{t('site_renter_action')}</Link>
          </Steps>
          <Steps name="resident_path">
            <Link className="button" to="/signup" state={{ from: '/new' }}>{t('site_resident_path_action')}</Link>
          </Steps>
        </div>
      </section>

      <section className="band rules">
        <div>
          <h2>{t('site_rules')}</h2>
          <p className="hint">{t('site_rules_hint')}</p>
          <a href={sitePage('terms.html')}>{t('site_rules_link')}</a>
        </div>
        <dl>
          {([['name', 'person'], ['report', 'comment'], ['edit', 'edit'], ['host', 'home']] as const).map(([name, icon]) => (
            <div key={name}>
              <dt><Icon name={icon} />{t(`site_rule_${name}`)}</dt>
              <dd>{t(`site_rule_${name}_hint`)}</dd>
            </div>
          ))}
        </dl>
      </section>

      <section className="band questions" id="questions">
        <h2>{t('site_questions')}</h2>
        <div>
          {['free', 'account', 'checked', 'airbnb', 'delete'].map((name) => (
            <details key={name}>
              <summary>{t(`site_ask_${name}`)}<Icon name="add" /></summary>
              <p>{t(`site_answer_${name}`)}</p>
            </details>
          ))}
        </div>
      </section>

      <section className="closing">
        <div>
          <h2>{t('site_closing')}</h2>
          <p>{t('site_closing_hint')}</p>
          <Link className="button accent" to="/signup">{t('site_start')}</Link>
        </div>
        <Street />
      </section>
    </>
  )
}

/** Only appears when there is something to show. */
function LatestReviews() {
  const [reviews, setReviews] = useState<Review[]>([])
  useEffect(() => {
    let current = true
    loadPublicLatest().then((found) => current && setReviews(found.reviews), () => {})
    return () => void (current = false)
  }, [])
  if (!reviews.length) return null
  return (
    <section className="band latest">
      <h2>{t('latest_reviews')}</h2>
      <p className="hint">{t('site_feed_hint')}</p>
      <div className="grid">
        {reviews.map((review) => <ReviewCard key={review.id} review={review} />)}
      </div>
    </section>
  )
}

function CitySearch() {
  const navigate = useNavigate()
  const [place, setPlace] = useState<Location>(language === 'pt' ? { country: BRAZIL } : {})
  const [tried, setTried] = useState(false)
  function submit(event: FormEvent) {
    event.preventDefault()
    setTried(true)
    if (place.city) navigate(searchPath(place.country!.iso2, place.state!.iso2, place.city.name))
  }
  return (
    <div className="citySearch">
      <form onSubmit={submit} role="search" aria-label={t('site_searching')}>
        <h2>{t('site_searching')}</h2>
        <LocationFields value={place} onChange={setPlace} />
        <button className="button accent">
          <Icon name="search" />
          {t('site_see_reviews')}
        </button>
        <p className="error" role="alert">{tried && !place.city && t('site_choose_city_error')}</p>
      </form>
      <nav aria-label={t('site_start_with')}>
        <span>{t('site_start_with')}</span>
        {CITIES.map(([state, city]) => <Link key={city} to={searchPath('BR', state, city)}>{city}</Link>)}
      </nav>
    </div>
  )
}

const ExampleReview = () => (
  <figure className="example">
    <figcaption>{t('site_example')}</figcaption>
    <div className="rating">
      <Tags platform="" type="Apartment" />
      <RatingStars rating={4} />
    </div>
    <h3>{t('site_example_title')}</h3>
    <AddressLine address={EXAMPLE_ADDRESS} />
    <p className="line"><Icon name="date" /><span>{periodText('2024-02-01', '2025-07-31')}</span></p>
    <blockquote>{t('site_example_text')}</blockquote>
    <div className="talk">
      <p><strong>{t('site_example_asker')}</strong> {t('site_example_question')}</p>
      <p><strong>{t('site_example_author')}</strong> {t('site_example_answer')}</p>
    </div>
  </figure>
)

function Steps({ name, children }: { name: string; children: ReactNode }) {
  return (
    <div className="path">
      <h3>{t(`site_${name}`)}</h3>
      <ol>
        {NUMBERS.map((step) => <li key={step}><span>{t(`site_${name}_${step}`)}</span></li>)}
      </ol>
      {children}
    </div>
  )
}
