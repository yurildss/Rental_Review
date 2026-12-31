import {
  arrayRemove, arrayUnion, collection, deleteDoc, doc, documentId, getDoc, getDocs, limit, orderBy, query, serverTimestamp,
  startAfter, updateDoc, where, writeBatch, type QueryConstraint, type QueryDocumentSnapshot,
} from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import type { ReviewContent } from './form'
import { changeReview } from './lists'
import { errorText, showMessage } from './messages'
import { loadBlocked } from './moderation'
import { toReview, without, withoutCommentsOf, type Comment, type Review } from './model'
import { t } from './texts'

const PAGE = 6
const reviews = collection(db, 'reviews')
/**
 * What visitors read: a copy, without who wrote, liked, saved or commented, of the reviews whose
 * author allows it. The security rules require it to be equal to the review.
 */
const publicReviews = collection(db, 'publicReviews')
const PUBLIC_MATCHES = 50 // The most that the rules allow

const blockedIds = async () => new Set(Object.keys(await loadBlocked()))

export interface FeedPage {
  reviews: Review[]
  /** Where the next page starts; null at the end of the feed. */
  next: QueryDocumentSnapshot | null
}

/** Newest first. Reads on when blocked people leave the page short, as the app does. */
export async function loadFeed(after: QueryDocumentSnapshot | null): Promise<FeedPage> {
  const blocked = await blockedIds()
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
  const [found, blocked] = await Promise.all([getDoc(doc(reviews, id)), blockedIds()])
  return found.exists() ? withoutCommentsOf(toReview(found.id, found.data()), blocked) : null
}

/** Every match, newest first. Sorting here avoids a composite index for each filter. */
async function loadAll(filter: QueryConstraint): Promise<FeedPage> {
  const [{ docs }, blocked] = await Promise.all([getDocs(query(reviews, filter)), blockedIds()])
  const found = without(docs.map((review) => toReview(review.id, review.data())), blocked)
  return { reviews: found.sort((a, b) => b.timestamp - a.timestamp), next: null }
}

export const loadCity = (city: string) => loadAll(where('address.city.name', '==', city))
export const loadFavorites = (userId: string) => loadAll(where('favoriteIdsUsers', 'array-contains', userId))
export const loadWrittenBy = (userId: string) => loadAll(where('userId', '==', userId))

const loadPublic = async (...filters: QueryConstraint[]): Promise<FeedPage> => {
  const { docs } = await getDocs(query(publicReviews, ...filters))
  return { reviews: docs.map((review) => toReview(review.id, review.data())).sort((a, b) => b.timestamp - a.timestamp), next: null }
}
export const loadPublicLatest = () => loadPublic(orderBy('timestamp', 'desc'), limit(PAGE))
export const loadPublicCity = (city: string) => loadPublic(where('address.city.name', '==', city), limit(PUBLIC_MATCHES))
export async function loadPublicReview(id: string): Promise<Review | null> {
  const found = await getDoc(doc(publicReviews, id))
  return found.exists() ? toReview(id, found.data()) : null
}
export const isOpenToVisitors = async (id: string) => (await getDoc(doc(publicReviews, id))).exists()

const toDocument = ({ photos, ...content }: ReviewContent) => ({ ...content, imageUri: photos })

/** Returns the id of the new review. */
export async function publishReview(content: ReviewContent, userId: string, openToVisitors: boolean): Promise<string> {
  const review = doc(reviews)
  const shown = { ...toDocument(content), timestamp: serverTimestamp() }
  const batch = writeBatch(db)
  batch.set(review, { ...shown, userId, likesIds: [], comments: [], favoriteIdsUsers: [] })
  if (openToVisitors) batch.set(doc(publicReviews, review.id), shown)
  await batch.commit()
  return review.id
}

/** Leaves likes, comments, favorites, author and date as they are. */
export async function updateReview(id: string, content: ReviewContent, openToVisitors: boolean) {
  const review = doc(reviews, id)
  const copy = doc(publicReviews, id)
  const batch = writeBatch(db)
  batch.update(review, toDocument(content))
  if (openToVisitors) {
    const timestamp = (await getDoc(review)).get('timestamp')
    batch.set(copy, { ...toDocument(content), ...(timestamp && { timestamp }) })
  } else {
    batch.delete(copy)
  }
  await batch.commit()
  changeReview(id, (review) => ({ ...review, ...content }))
}

function deleteWithCopy(id: string) {
  const batch = writeBatch(db)
  batch.delete(doc(reviews, id))
  batch.delete(doc(publicReviews, id))
  return batch.commit()
}

export async function deleteReview(id: string) {
  await deleteWithCopy(id)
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

const PAGE_TO_CLEAN = 100

/**
 * Everything the user published or marked, and the reports they sent. Reads every review: Firestore
 * cannot search for the author inside the comments. Can be repeated if it fails halfway.
 */
export async function deleteUserData(userId: string) {
  const reports = await getDocs(query(collection(db, 'reports'), where('reporterId', '==', userId)))
  for (const report of reports.docs) await deleteDoc(report.ref)
  let after: QueryConstraint[] = []
  for (;;) {
    const { docs } = await getDocs(query(reviews, orderBy(documentId()), ...after, limit(PAGE_TO_CLEAN)))
    for (const review of docs) await removeUser(review, userId)
    if (docs.length < PAGE_TO_CLEAN) return
    after = [startAfter(docs[docs.length - 1])]
  }
}

async function removeUser(review: QueryDocumentSnapshot, userId: string) {
  const data = review.data()
  if (data.userId === userId) return deleteWithCopy(review.id)
  for (const field of ['likesIds', 'favoriteIdsUsers']) {
    if (Array.isArray(data[field]) && data[field].includes(userId)) {
      await updateDoc(review.ref, { [field]: arrayRemove(userId) })
    }
  }
  // One at a time, as the security rules require
  for (const comment of Array.isArray(data.comments) ? data.comments : []) {
    if (comment?.userId === userId) await updateDoc(review.ref, { comments: arrayRemove(comment) })
  }
}
