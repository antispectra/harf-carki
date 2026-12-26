// Uygulama içi: Google girişi tarayıcı penceresi yerine Android'in kendi hesap seçicisiyle yapılır
import { GoogleAuthProvider, signInWithCredential, reauthenticateWithCredential } from './firebase-auth-asil.js';
export * from './firebase-auth-asil.js';
const kimlik = async () => GoogleAuthProvider.credential(await window.YEREL.cagir('google'));
export async function signInWithPopup(auth) { return signInWithCredential(auth, await kimlik()); }
export async function signInWithRedirect(auth) { return signInWithPopup(auth); }
export async function reauthenticateWithPopup(user) { return reauthenticateWithCredential(user, await kimlik()); }
export async function getRedirectResult() { return null; }
