package com.haseeb.unplug.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

interface AuthRepository {
    val currentUser: FirebaseUser?
    val authState: Flow<FirebaseUser?>
    suspend fun signUp(email: String, password: String): Result<Boolean>
    suspend fun signIn(email: String, password: String): Result<Boolean>
    suspend fun signInWithGoogle(activity: Activity): Result<Boolean>
    suspend fun signOut(): Result<Unit>
    suspend fun hasProfile(uid: String): Result<Boolean>
    suspend fun reserveUsername(username: String, displayName: String): Result<Unit>
}

class UsernameTakenException : IllegalStateException("That username is already taken")
class InvalidUsernameException : IllegalArgumentException("Use 3–20 lowercase letters, numbers, underscores, or periods")

fun normalizeUsername(value: String): String = value.trim().lowercase(Locale.ROOT)
fun isValidUsername(value: String): Boolean = value.matches(Regex("^[a-z0-9_.]{3,20}$"))

class FirebaseAuthRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AuthRepository {
    override val currentUser: FirebaseUser? get() = auth.currentUser
    override val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signUp(email: String, password: String): Result<Boolean> = runCatching {
        withTimeout(10_000) { auth.createUserWithEmailAndPassword(email.trim(), password).await().user }
            ?: error("Account could not be created")
        false
    }.recoverCatching { throw humanize(it) }

    override suspend fun signIn(email: String, password: String): Result<Boolean> = runCatching {
        val user = withTimeout(10_000) { auth.signInWithEmailAndPassword(email.trim(), password).await().user }
            ?: error("Sign-in could not be completed")
        hasProfile(user.uid).getOrThrow()
    }.recoverCatching { throw humanize(it) }

    override suspend fun signInWithGoogle(activity: Activity): Result<Boolean> = runCatching {
        val credentialManager = CredentialManager.create(context)
        val clientIdResource = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        check(clientIdResource != 0) { "Google sign-in configuration is missing" }
        val googleOption = GetGoogleIdOption.Builder()
            .setServerClientId(context.getString(clientIdResource))
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleOption).build()
        val credential = withTimeout(10_000) { credentialManager.getCredential(activity, request).credential }
        require(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Google sign-in did not return a valid account"
        }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        val user = withTimeout(10_000) { auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await().user }
            ?: error("Google sign-in could not be completed")
        hasProfile(user.uid).getOrThrow()
    }.recoverCatching { throw humanize(it) }

    override suspend fun signOut(): Result<Unit> = runCatching { auth.signOut() }

    override suspend fun hasProfile(uid: String): Result<Boolean> = runCatching {
        withTimeout(10_000) { firestore.collection("users").document(uid).get().await().exists() }
    }.recoverCatching { throw humanize(it) }

    override suspend fun reserveUsername(username: String, displayName: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Sign in again to finish setting up your account")
        val lower = normalizeUsername(username)
        if (!isValidUsername(lower)) throw InvalidUsernameException()
        val name = displayName.trim().take(40).ifBlank { lower }
        val userRef = firestore.collection("users").document(user.uid)
        val usernameRef = firestore.collection("usernames").document(lower)
        withTimeout(10_000) { firestore.runTransaction { transaction ->
            val reservation = transaction.get(usernameRef)
            val profile = transaction.get(userRef)
            if (reservation.exists() && reservation.getString("uid") != user.uid) throw UsernameTakenException()
            if (profile.exists() && profile.getString("usernameLower") != lower) throw UsernameTakenException()
            if (!profile.exists()) {
                transaction.set(userRef, mapOf(
                    "username" to lower,
                    "usernameLower" to lower,
                    "displayName" to name,
                    "photoUrl" to null,
                    "bio" to "",
                    "streak" to 0,
                    "lastActiveDate" to SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()),
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                ))
            }
            transaction.set(usernameRef, mapOf("uid" to user.uid), SetOptions.merge())
            null
        }.await() }
    }.recoverCatching { throw humanize(it) }

    private fun humanize(throwable: Throwable): Throwable {
        var root = throwable
        while (root.cause != null && root.cause !== root) root = root.cause!!
        return when (root) {
            is UsernameTakenException, is InvalidUsernameException -> root
            is FirebaseAuthWeakPasswordException -> IllegalStateException("Choose a stronger password and try again.", root)
            is FirebaseAuthUserCollisionException -> IllegalStateException("An account already uses this email. Sign in instead.", root)
            is FirebaseAuthInvalidCredentialsException -> IllegalStateException("Check your email and password, then try again.", root)
            is FirebaseNetworkException, is TimeoutCancellationException -> IllegalStateException("Connection timed out. Check your connection and retry.", root)
            else -> IllegalStateException("Something went wrong. Check your connection and try again.", root)
        }
    }
}
