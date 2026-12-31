import { airbnbListingUrl, AIRBNB, type City, type Country, type Review, type State } from './model'

export interface Location {
  country?: Country
  state?: State
  city?: City
}

/** What is being typed. Photos are addresses, when already published, or files. */
export interface ReviewForm extends Location {
  title: string
  rating: number
  review: string
  type: string
  platform: string
  listingUrl: string
  startDate: string
  endDate: string
  street: string
  number: string
  zip: string
  photos: (string | Blob)[]
  /** Whether people without an account can read it too. */
  openToVisitors: boolean
}

/** The fields that the form changes, as they are saved. */
export type ReviewContent = Pick<
  Review,
  'title' | 'rating' | 'review' | 'type' | 'platform' | 'listingUrl' | 'startDate' | 'endDate' | 'address' | 'photos'
>

export const emptyForm: ReviewForm = {
  title: '', rating: 0, review: '', type: '', platform: '', listingUrl: '', startDate: '', endDate: '',
  street: '', number: '', zip: '', photos: [], openToVisitors: true,
}

export const toForm = ({ address, ...review }: Review, openToVisitors: boolean): ReviewForm => ({
  openToVisitors,
  title: review.title,
  rating: review.rating,
  review: review.review,
  type: review.type,
  platform: review.platform,
  listingUrl: review.listingUrl,
  startDate: review.startDate,
  endDate: review.endDate,
  photos: review.photos,
  street: address.street,
  number: address.number,
  zip: address.zip,
  country: address.country.name ? address.country : undefined,
  state: address.state.name ? address.state : undefined,
  city: address.city.name ? address.city : undefined,
})

export type FormErrors = Partial<Record<'title' | 'type' | 'listingUrl' | 'startDate' | 'endDate' | keyof Location, string>>

/** Name of the text for each wrong field, with the same rules as the app. */
export function errorsOf(form: ReviewForm): FormErrors {
  const listing = form.platform === AIRBNB && form.listingUrl.trim()
  return Object.fromEntries(
    Object.entries({
      title: !form.title.trim() && 'title_required',
      type: !form.type && 'type_required',
      country: !form.country && 'country_required',
      state: !form.state && 'state_required',
      city: !form.city && 'city_required',
      listingUrl: listing && !airbnbListingUrl(listing) && 'listing_invalid',
      startDate: !form.startDate && 'start_date_required',
      endDate: !form.endDate
        ? 'end_date_required'
        : form.startDate && form.endDate < form.startDate && 'site_dates_order',
    }).filter(([, error]) => error),
  )
}

/** Only for a form without errors. The address of who hosts on Airbnb is never saved. */
export function toContent(form: ReviewForm, photos: string[]): ReviewContent {
  const airbnb = form.platform === AIRBNB
  return {
    title: form.title.trim(),
    rating: form.rating,
    review: form.review.trim(),
    type: form.type,
    platform: form.platform,
    listingUrl: (airbnb && airbnbListingUrl(form.listingUrl)) || '',
    startDate: form.startDate,
    endDate: form.endDate,
    address: {
      street: airbnb ? '' : form.street.trim(),
      number: airbnb ? '' : form.number.trim(),
      zip: form.zip,
      country: form.country!,
      state: form.state!,
      city: form.city!,
      countryCode: form.country!.iso2,
    },
    photos,
  }
}
