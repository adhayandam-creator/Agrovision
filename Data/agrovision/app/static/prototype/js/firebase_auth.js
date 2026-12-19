/**
 * AGROVISION — Firebase Authentication Web SDK Bridge
 * Uses modular Firebase Auth SDK (v11.4.0) for Google Sign-In.
 */
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.4.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
  deleteUser,
  reauthenticateWithPopup,
} from "https://www.gstatic.com/firebasejs/11.4.0/firebase-auth.js";

const firebaseConfig = {
  apiKey: "AIzaSyB_tRhIU_a86_KcmMu-rV8WRotsvEWAvb0",
  authDomain: "agrovision-agritech-26180.firebaseapp.com",
  projectId: "agrovision-agritech-26180",
  storageBucket: "agrovision-agritech-26180.firebasestorage.app",
  messagingSenderId: "1030035197820",
  appId: "1:1030035197820:web:be1115912a2f08fade1ef9",
};

const firebaseApp = initializeApp(firebaseConfig);
const firebaseAuth = getAuth(firebaseApp);
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

window.AgroFirebaseAuth = {
  app: firebaseApp,
  auth: firebaseAuth,
  isReady: true,

  async signInWithGoogle() {
    const result = await signInWithPopup(firebaseAuth, googleProvider);
    const user = result.user;
    const idToken = await user.getIdToken();
    return {
      uid: user.uid,
      email: user.email || "",
      displayName: user.displayName || (user.email ? user.email.split("@")[0] : "Farmer"),
      photoURL: user.photoURL || "",
      emailVerified: Boolean(user.emailVerified),
      idToken,
    };
  },

  async signOutGoogle() {
    try {
      await signOut(firebaseAuth);
    } catch (err) {
      console.warn("Firebase signOut warning:", err);
    }
  },

  async deleteCurrentGoogleUser() {
    const user = firebaseAuth.currentUser;
    if (!user) return { deleted: false, reason: "no_firebase_session" };
    try {
      await deleteUser(user);
      return { deleted: true };
    } catch (err) {
      if (err && err.code === "auth/requires-recent-login") {
        await reauthenticateWithPopup(user, googleProvider);
        await deleteUser(firebaseAuth.currentUser || user);
        return { deleted: true, reauthenticated: true };
      }
      throw err;
    }
  },

  onAuthChange(callback) {
    return onAuthStateChanged(firebaseAuth, callback);
  },
};
