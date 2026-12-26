package com.example.projectmobile

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore

object AuthRepository {

    private const val USERS_COLLECTION = "users"

    data class UserProfile(
        val uid: String,
        val username: String,
        val email: String,
        val role: String
    )

    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun isSignedIn(): Boolean {
        return try {
            FirebaseAuth.getInstance().currentUser != null
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun currentUserEmail(): String? {
        return try {
            FirebaseAuth.getInstance().currentUser?.email
        } catch (_: IllegalStateException) {
            null
        }
    }

    fun signOut() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: IllegalStateException) {
            // Firebase not initialized
        }
    }

    fun signUp(
        username: String,
        email: String,
        password: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanUsername = username.trim()
        val usernameLower = cleanUsername.lowercase()
        val cleanEmail = email.trim().lowercase()

        val db = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()

        db.collection(USERS_COLLECTION)
            .whereEqualTo("usernameLower", usernameLower)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    onError("That username is already taken. Try another one.")
                    return@addOnSuccessListener
                }

                auth.createUserWithEmailAndPassword(cleanEmail, password)
                    .addOnSuccessListener { result ->
                        val uid = result.user?.uid
                        if (uid == null) {
                            onError("Could not create account. Please try again.")
                            return@addOnSuccessListener
                        }

                        val profileMap = hashMapOf(
                            "username" to cleanUsername,
                            "usernameLower" to usernameLower,
                            "email" to cleanEmail,
                            "role" to "Customer"
                        )

                        db.collection(USERS_COLLECTION)
                            .document(uid)
                            .set(profileMap)
                            .addOnSuccessListener {
                                onSuccess(UserProfile(uid, cleanUsername, cleanEmail, "Customer"))
                            }
                            .addOnFailureListener { e ->
                                onError(readableError(e, "Account created, but saving profile failed."))
                            }
                    }
                    .addOnFailureListener { e ->
                        onError(readableError(e, "Could not create account."))
                    }
            }
            .addOnFailureListener { e ->
                onError(readableError(e, "Could not check username availability."))
            }
    }

    fun signIn(
        identifier: String,
        password: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanId = identifier.trim()
        if (cleanId.contains("@")) {
            signInWithEmail(cleanId.lowercase(), password, onSuccess, onError)
        } else {
            val db = FirebaseFirestore.getInstance()
            db.collection(USERS_COLLECTION)
                .whereEqualTo("usernameLower", cleanId.lowercase())
                .limit(1)
                .get()
                .addOnSuccessListener { snapshot ->
                    val doc = snapshot.documents.firstOrNull()
                    val email = doc?.getString("email")
                    if (email.isNullOrBlank()) {
                        onError("Invalid username or password.")
                    } else {
                        signInWithEmail(email, password, onSuccess, onError)
                    }
                }
                .addOnFailureListener { e ->
                    onError(readableError(e, "Could not look up username."))
                }
        }
    }

    private fun signInWithEmail(
        email: String,
        password: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        val auth = FirebaseAuth.getInstance()
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Sign in failed. Please try again.")
                    return@addOnSuccessListener
                }
                fetchProfileByUid(uid, email, onSuccess, onError)
            }
            .addOnFailureListener { e ->
                onError(readableError(e, "Invalid username or password."))
            }
    }

    fun fetchCurrentProfile(
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            onError("Not signed in.")
            return
        }
        fetchProfileByUid(user.uid, user.email.orEmpty(), onSuccess, onError)
    }

    private fun fetchProfileByUid(
        uid: String,
        fallbackEmail: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        FirebaseFirestore.getInstance()
            .collection(USERS_COLLECTION)
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val username = doc.getString("username")
                    ?: fallbackEmail.substringBefore("@").ifBlank { "Customer" }
                val email = doc.getString("email") ?: fallbackEmail
                val role = doc.getString("role") ?: "Customer"
                onSuccess(UserProfile(uid, username, email, role))
            }
            .addOnFailureListener { e ->
                onError(readableError(e, "Could not load account profile."))
            }
    }

    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim().lowercase()
        FirebaseAuth.getInstance()
            .sendPasswordResetEmail(cleanEmail)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                onError(readableError(e, "Could not send password reset email."))
            }
    }

    fun lookupUsernameByEmail(
        email: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim().lowercase()
        FirebaseFirestore.getInstance()
            .collection(USERS_COLLECTION)
            .whereEqualTo("email", cleanEmail)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val username = snapshot.documents.firstOrNull()?.getString("username")
                if (username.isNullOrBlank()) {
                    onError("No account found for that email address.")
                } else {
                    onSuccess(username)
                }
            }
            .addOnFailureListener { e ->
                onError(readableError(e, "Could not look up username."))
            }
    }

    private fun readableError(e: Exception, fallback: String): String {
        return when (e) {
            is FirebaseAuthUserCollisionException -> "That email is already registered."
            is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters."
            is FirebaseAuthInvalidUserException -> "No account found with those details."
            is FirebaseAuthInvalidCredentialsException -> "Invalid email, username, or password."
            is FirebaseNetworkException -> "No internet connection. Check your network and try again."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }
}
