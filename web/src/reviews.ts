import {
  collection, doc, getDoc, getDocs, limit, orderBy, query, startAfter, type QueryDocumentSnapshot,
} from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import { toReview, without, withoutCommentsOf, type Review } from './model'

const PAGE = 6
const reviews = collection(db, 'reviews')

async function loadBlocked(): Promise<Set<string>> {
  const user = auth.currentUser
  if (!user) return new Set()
  const profile = await getDoc(doc(db, 'users', user.uid))
  return new Set(Object.keys(profile.data()?.blocked ?? {}))
}

export interface FeedPage {
  reviews: Review[]
  /** Where the next page starts; null at the end of the feed. */
  next: QueryDocumentSnapshot | null
}

/** Newest first. Reads on when blocked people leave the page short, as the app does. */
export async function loadFeed(after: QueryDocumentSnapshot | null): Promise<FeedPage> {
  const blocked = await loadBlocked()
  const page: Review[] = []
  for (;;) {
    const start = after ? [startAfter(after)] : []
    const { docs } = await getDocs(query(reviews, orderBy('timestamp', 'desc'), ...start, limit(PAGE)))
    page.push(...without(docs.map((found) => toReview(found.id, found.data())), blocked))
    if (docs.length < PAGE) return { reviews: page, next: null }
    after = docs[docs.length - 1]
    if (page.length >= PAGE) return { reviews: page, next: after }
  }
}

export async function loadReview(id: string): Promise<Review | null> {
  const [found, blocked] = await Promise.all([getDoc(doc(reviews, id)), loadBlocked()])
  return found.exists() ? withoutCommentsOf(toReview(found.id, found.data()), blocked) : null
}
