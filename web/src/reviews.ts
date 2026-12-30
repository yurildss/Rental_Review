import {
  addDoc, arrayRemove, arrayUnion, collection, deleteDoc, doc, getDoc, getDocs, limit, orderBy, query, serverTimestamp,
  startAfter, updateDoc, where, type QueryConstraint, type QueryDocumentSnapshot,
} from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import type { ReviewContent } from './form'
import { changeReview } from './lists'
import { errorText, showMessage } from './messages'
import { toReview, without, withoutCommentsOf, type Comment, type Review } from './model'
import { t } from './texts'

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

/** Every match, newest first. Sorting here avoids a composite index for each filter. */
async function loadAll(filter: QueryConstraint): Promise<FeedPage> {
  const [{ docs }, blocked] = await Promise.all([getDocs(query(reviews, filter)), loadBlocked()])
  const found = without(docs.map((review) => toReview(review.id, review.data())), blocked)
  return { reviews: found.sort((a, b) => b.timestamp - a.timestamp), next: null }
}

export const loadCity = (city: string) => loadAll(where('address.city.name', '==', city))
export const loadFavorites = (userId: string) => loadAll(where('favoriteIdsUsers', 'array-contains', userId))
export const loadWrittenBy = (userId: string) => loadAll(where('userId', '==', userId))

const toDocument = ({ photos, ...content }: ReviewContent) => ({ ...content, imageUri: photos })

/** Returns the id of the new review. */
export async function publishReview(content: ReviewContent, userId: string): Promise<string> {
  const { id } = await addDoc(reviews, {
    ...toDocument(content),
    userId,
    timestamp: serverTimestamp(),
    likesIds: [],
    comments: [],
    favoriteIdsUsers: [],
  })
  return id
}

/** Leaves likes, comments, favorites, author and date as they are. */
export async function updateReview(id: string, content: ReviewContent) {
  await updateDoc(doc(reviews, id), toDocument(content))
  changeReview(id, (review) => ({ ...review, ...content }))
}

export async function deleteReview(id: string) {
  await deleteDoc(doc(reviews, id))
  changeReview(id, () => null)
}

/** Shows the change at once, and undoes it if it could not be saved. */
export async function toggle(review: Review, field: 'likesIds' | 'favoriteIdsUsers', userId: string) {
  const on = !review[field].includes(userId)
  const set = (included: boolean) =>
    changeReview(review.id, (current) => {
      const others = current[field].filter((id) => id !== userId)
      return { ...current, [field]: included ? [...others, userId] : others }
    })
  set(on)
  try {
    await updateDoc(doc(reviews, review.id), { [field]: on ? arrayUnion(userId) : arrayRemove(userId) })
  } catch (error) {
    set(!on)
    showMessage(t(errorText(error)))
  }
}

export async function sendComment(reviewId: string, text: string, userId: string) {
  const comment: Comment = { userId, comment: text, userName: auth.currentUser?.displayName ?? '' }
  await updateDoc(doc(reviews, reviewId), { comments: arrayUnion({ ...comment, timestamp: new Date() }) })
  changeReview(reviewId, (review) => ({ ...review, comments: [...review.comments, comment] }))
}
