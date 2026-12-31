/** Same documents as the Android app: see `model/Review.kt` and `helper/ReviewMapper.kt`. */
export interface Country {
  name: string
  iso2: string
  iso3: string
}

export interface State {
  countryCode: string
  name: string
  iso2: string
}

export interface City {
  id: number
  name: string
}

export interface Address {
  street: string
  number: string
  zip: string
  city: City
  state: State
  country: Country
  countryCode: string
}

/** `platform` of a stay booked there; empty means a regular rental. */
export const AIRBNB = 'Airbnb'
export const PROPERTY_TYPES = ['House', 'Apartment', 'Studio', 'Room', 'Commercial Space', 'Other']

export interface Comment {
  userId: string
  comment: string
  userName: string
}

export interface Review {
  id: string
  title: string
  rating: number
  review: string
  type: string
  platform: string
  listingUrl: string
  startDate: string
  endDate: string
  address: Address
  likesIds: string[]
  comments: Comment[]
  favoriteIdsUsers: string[]
  userId: string
  photos: string[]
  /** In milliseconds. */
  timestamp: number
}

type Data = Record<string, unknown>
const asText = (value: unknown) => (typeof value === 'string' ? value : '')
const asData = (value: unknown): Data => (value && typeof value === 'object' ? (value as Data) : {})
const asList = (value: unknown): unknown[] => (Array.isArray(value) ? value : [])
const asTexts = (value: unknown) => asList(value).filter((item) => typeof item === 'string')

export function toReview(id: string, data: Data): Review {
  const address = asData(data.address)
  const [city, state, country] = [address.city, address.state, address.country].map(asData)
  const timestamp = data.timestamp as { toMillis?: () => number } | null | undefined
  // Old reviews have a single photo, as text
  const photos = typeof data.imageUri === 'string' ? [data.imageUri] : asTexts(data.imageUri)
  return {
    id,
    title: asText(data.title),
    rating: Number(data.rating) || 0,
    review: asText(data.review),
    type: asText(data.type),
    platform: asText(data.platform),
    listingUrl: asText(data.listingUrl),
    startDate: asText(data.startDate),
    endDate: asText(data.endDate),
    address: {
      street: asText(address.street),
      number: asText(address.number),
      zip: asText(address.zip),
      city: { id: Number(city.id) || 0, name: asText(city.name) },
      state: { countryCode: asText(state.countryCode), name: asText(state.name), iso2: asText(state.iso2) },
      country: { name: asText(country.name), iso2: asText(country.iso2), iso3: asText(country.iso3) },
      countryCode: asText(address.countryCode),
    },
    likesIds: asTexts(data.likesIds),
    comments: asList(data.comments).map((item) => {
      const comment = asData(item)
      return { userId: asText(comment.userId), comment: asText(comment.comment), userName: asText(comment.userName) }
    }),
    favoriteIdsUsers: asTexts(data.favoriteIdsUsers),
    userId: asText(data.userId),
    // The browser refuses http photos in an https page
    photos: photos.filter(Boolean).map((url) => url.replace(/^http:/, 'https:')),
    timestamp: timestamp?.toMillis?.() ?? 0,
  }
}

/** Leaves out what blocked people published. */
export const without = (reviews: Review[], blocked: Set<string>) =>
  reviews.filter((review) => !blocked.has(review.userId)).map((review) => withoutCommentsOf(review, blocked))

export const withoutCommentsOf = (review: Review, blocked: Set<string>): Review => ({
  ...review,
  comments: review.comments.filter((comment) => !blocked.has(comment.userId)),
})

const LISTING =
  /^(?:https?:\/\/)?(?:[a-z-]+\.)?airbnb\.(?:com|(?:com?\.)?[a-z]{2})\/(rooms\/(?:plus\/|luxury\/)?\d+|h\/[\w-]+)\/?(?:[?#]\S*)?$/i
const SHORT_LINK = /^(?:https?:\/\/)?abnb\.me\/(\w+)\/?(?:[?#]\S*)?$/i

/** The address of an Airbnb listing, or null for anything else. Same as `model/Airbnb.kt`. */
export function airbnbListingUrl(text: string): string | null {
  const link = text.trim()
  const listing = LISTING.exec(link)
  if (listing) return `https://www.airbnb.com/${listing[1]}`
  const short = SHORT_LINK.exec(link)
  return short && `https://abnb.me/${short[1]}`
}

export const isValidEmail = (text: string) => /^[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}$/i.test(text)
export const isValidPassword = (text: string) => /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])\S{6,}$/.test(text)
