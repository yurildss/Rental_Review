import {
  createUserWithEmailAndPassword, deleteUser, EmailAuthProvider, reauthenticateWithCredential, sendPasswordResetEmail, signInWithEmailAndPassword, signOut, updateProfile,
} from 'firebase/auth'
import { deleteDoc, doc, setDoc } from 'firebase/firestore/lite'
import { auth, db } from './firebase'
import { forgetLists } from './lists'
import { deleteUserData } from './reviews'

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

/** The login goes last: if anything fails before it, the user can try again. */
export async function deleteAccount(password: string) {
  const user = auth.currentUser!
  await reauthenticateWithCredential(user, EmailAuthProvider.credential(user.email ?? '', password))
  await deleteUserData(user.uid)
  await deleteDoc(doc(db, 'users', user.uid))
  await deleteUser(user)
  forgetLists()
}
