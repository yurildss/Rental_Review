import {
  createUserWithEmailAndPassword, sendPasswordResetEmail, signInWithEmailAndPassword, signOut, updateProfile,
} from 'firebase/auth'
import { doc, setDoc } from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import { forgetLists } from './lists'

export async function register(name: string, email: string, password: string) {
  const { user } = await createUserWithEmailAndPassword(auth, email, password)
  await updateProfile(user, { displayName: name })
  await setDoc(doc(db, 'users', user.uid), { id: user.uid, name, email: user.email ?? '' })
}

export const logIn = (email: string, password: string) => signInWithEmailAndPassword(auth, email, password)
export async function logOut() {
  await signOut(auth)
  forgetLists()
}
export const sendPasswordEmail = (email: string) => sendPasswordResetEmail(auth, email)
