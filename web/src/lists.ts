import type { FeedPage } from './reviews'
import type { Review } from './model'

/** Returns the review as it is now, or null when it was deleted. */
export type Change = (review: Review) => Review | null
type Listener = (id: string, change: Change) => void

export interface SavedList extends FeedPage {
  scroll: number
}

// Lists as they were left, by entry of the browser history, to go back to the same place
const saved = new Map<string, SavedList>()
const listeners = new Set<Listener>()

export const savedList = (key: string) => saved.get(key)
export const saveList = (key: string, list: SavedList) => void saved.set(key, list)
export const forgetLists = () => saved.clear()

export const applyChange = (reviews: Review[], id: string, change: Change) =>
  reviews.flatMap((review) => (review.id === id ? (change(review) ?? []) : review))

/** Changes a review in every list and page that shows it. */
export function changeReview(id: string, change: Change) {
  for (const [key, list] of saved) saved.set(key, { ...list, reviews: applyChange(list.reviews, id, change) })
  listeners.forEach((listener) => listener(id, change))
}

export function onReviewChange(listener: Listener) {
  listeners.add(listener)
  return () => void listeners.delete(listener)
}
