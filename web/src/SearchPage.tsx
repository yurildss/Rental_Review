import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigationType, useSearchParams } from 'react-router'
import { EmptyState, Icon, usePageTitle } from './components'
import type { Location } from './form'
import { localizedPlace } from './labels'
import { LocationFields } from './LocationFields'
import { citiesOf, loadCountries, loadPlaces, statesOf } from './locations'
import { AIRBNB, type Review } from './model'
import { ReviewList } from './ReviewList'
import { loadCity, loadPublicCity } from './reviews'
import { t } from './texts'

const REGULAR = 'regular'

export const searchPath = (country: string, state: string, city: string) => `/search?${new URLSearchParams({ country, state, city })}`

/** The search is in the address of the page, which can be shared. */
export function SearchPage({ userId }: { userId?: string }) {
  const [params, setParams] = useSearchParams()
  const { state, pathname, search: address } = useLocation()
  const [country, region, city, platform] = ['country', 'state', 'city', 'platform'].map((name) => params.get(name) ?? '')
  const search = JSON.stringify([country, region, city, state?.at])
  const [place, setPlace] = useState<Location>({})
  const results = useRef<HTMLElement>(null)
  usePageTitle(city ? t('site_reviews_in', city) : t('find_reviews'))

  // The filters follow the address, also when going back
  useEffect(() => {
    let current = true
    findPlace(country, region, city).then((found) => current && setPlace(found), () => {})
    return () => void (current = false)
  }, [country, region, city])

  function submit(event: FormEvent) {
    event.preventDefault()
    if (!place.city) return
    // The time makes the same search load again
    setParams({ country: place.country!.iso2, state: place.state!.iso2, city: place.city.name }, { state: { at: Date.now() } })
  }
  // On a phone the results are below the filters. Only after a search, not when coming back
  const searchedAt = useNavigationType() === 'POP' ? undefined : state?.at
  useEffect(() => {
    if (searchedAt && matchMedia('(max-width: 860px)').matches) results.current?.scrollIntoView({ behavior: 'smooth' })
  }, [searchedAt])
  function choosePlatform(chosen: string) {
    const next = new URLSearchParams(params)
    if (chosen) next.set('platform', chosen)
    else next.delete('platform')
    setParams(next, { replace: true, state })
  }
  const isShown = (review: Review) => !platform || (review.platform === AIRBNB) === (platform === AIRBNB)
  // The city stands for the country in the ones without cities
  const cityName = localizedPlace(city, place.country)

  return (
    <div className="page search">
      <form className="filters" onSubmit={submit}>
        <h1>{t('find_reviews')}</h1>
        <LocationFields value={place} onChange={setPlace} />
        <button className="button" disabled={!place.city}>
          <Icon name="search" />
          {t('search')}
        </button>
      </form>
      <section ref={results} aria-live="polite">
        {city ? (
          <>
            <h2 className="results">{t('site_reviews_in', cityName)}</h2>
            <ReviewList
              key={search}
              userId={userId}
              load={() => (userId ? loadCity(city) : loadPublicCity(city))}
              filter={isShown}
              toolbar={(reviews) =>
                new Set(reviews.map((review) => review.platform)).size > 1 && (
                  <div className="chips" role="group" aria-label={t('property')}>
                    {[['', 'filter_all'], [REGULAR, 'filter_regular'], [AIRBNB, 'filter_airbnb']].map(([value, label]) => (
                      <button key={value} aria-pressed={platform === value} onClick={() => choosePlatform(value)}>
                        {t(label)}
                      </button>
                    ))}
                  </div>
                )
              }
              empty={<EmptyState inPage title={t('no_reviews_in', cityName)} hint={t('no_reviews_in_hint')} />}
            />
            {!userId && (
              <p className="notice visitor">
                {t('site_visitor_search')}
                <Link to="/login" state={{ from: pathname + address }}>{t('log_in')}</Link>
              </p>
            )}
          </>
        ) : (
          <EmptyState inPage title={t('site_choose_city')} hint={t('site_choose_city_hint')} />
        )}
      </section>
    </div>
  )
}

async function findPlace(countryCode: string, stateCode: string, cityName: string): Promise<Location> {
  const country = countryCode ? (await loadCountries()).find(({ iso2 }) => iso2 === countryCode) : undefined
  if (!country) return {}
  const places = await loadPlaces(country.iso2)
  const state = statesOf(country, places).find(({ iso2 }) => iso2 === stateCode)
  if (!state) return { country }
  return { country, state, city: citiesOf(state, places).find(({ name }) => name === cityName) }
}
