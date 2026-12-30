import {
  addDoc, collection, deleteField, doc, FieldPath, getDoc, serverTimestamp, setDoc, updateDoc,
} from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import { changeReviews, forgetLists } from './lists'
import { withoutCommentsOf } from './model'

/** Someone's review or, when there is a comment, that comment on it. */
export interface ModerationTarget {
  reviewId: string
  authorId: string
  authorName: string
  comment?: string
}

/** What the report saves, always in English, and the name of the text that shows it. */
export const REASONS = {
  'False or misleading': 'reason_false',
  'Offensive, hateful or threatening': 'reason_offensive',
  'Sexual or illegal content': 'reason_illegal',
  'Shows personal information': 'reason_personal',
  'Spam or advertising': 'reason_spam',
  'Something else': 'reason_other',
}

const profileOf = (userId: string) => doc(db, 'users', userId)

/** From id to name. They are in the user's own profile, which nobody else reads. */
export async function loadBlocked(): Promise<Record<string, string>> {
  const user = auth.currentUser
  if (!user) return {}
  return (await getDoc(profileOf(user.uid))).data()?.blocked ?? {}
}

export async function block(userId: string, { authorId, authorName }: ModerationTarget) {
  // The id is for profiles that do not exist yet, required by the security rules
  await setDoc(profileOf(userId), { id: userId, blocked: { [authorId]: authorName } }, { merge: true })
  const blocked = new Set([authorId])
  changeReviews((review) => (review.userId === authorId ? null : withoutCommentsOf(review, blocked)))
}

export async function unblock(userId: string, blockedId: string) {
  await updateDoc(profileOf(userId), new FieldPath('blocked', blockedId), deleteField())
  forgetLists() // They were loaded without this person
}

/** Read in the Firebase console: the site and the app only write them. */
export const report = (userId: string, { authorId, reviewId, comment = '' }: ModerationTarget, reason: string) =>
  addDoc(collection(db, 'reports'), {
    reporterId: userId, reportedUserId: authorId, reviewId, comment, reason, timestamp: serverTimestamp(),
  })
