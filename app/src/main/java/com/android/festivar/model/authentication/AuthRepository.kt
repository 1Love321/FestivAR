// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.model.authentication

import androidx.credentials.Credential
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow

/**
 * Signs the user in and out, and tells who is signed in.
 *
 * The functions do not throw when they fail: the failure is in the [Result] they return. The
 * failures of [signInWithEmailAndPassword] and [signUpWithEmailAndPassword] with a known reason are
 * an [AuthException].
 */
interface AuthRepository {
  /** The signed-in user, or null when nobody is signed in. */
  val currentUser: FirebaseUser?
    get() = null

  /**
   * Emits the signed-in user now and at each sign-in or sign-out; null when nobody is signed in.
   */
  val currentUserFlow: Flow<FirebaseUser?>

  /**
   * Signs in with Google, or upgrades the current anonymous account if signed in anonymously. A
   * profile created or upgraded this way gets a name and a surname generated from the email. An
   * upgraded profile keeps the ones already set.
   *
   * @param credential The Google credential given by the Credential Manager.
   * @return The signed-in user, or the failure.
   */
  suspend fun signInWithGoogle(credential: Credential): Result<FirebaseUser>

  /**
   * Signs out of the app.
   *
   * @return A success, or the failure.
   */
  suspend fun signOut(): Result<Unit>

  /**
   * Signs in with an email and a password.
   *
   * @param email The email address of the account.
   * @param password The password of the account.
   * @return The signed-in user, or the failure.
   */
  suspend fun signInWithEmailAndPassword(email: String, password: String): Result<FirebaseUser>

  /**
   * Signs up with an email and a password, or upgrades the current anonymous account if signed in
   * anonymously. The profile gets a name and a surname generated from the email. An upgraded
   * profile keeps the ones already set.
   *
   * @param email The email address of the new account.
   * @param password The password of the new account.
   * @return The signed-in user, or the failure.
   */
  suspend fun signUpWithEmailAndPassword(email: String, password: String): Result<FirebaseUser>

  /**
   * Sends a password reset email.
   *
   * @param email The email address of the account.
   * @return A success, also when no account has this email, or the failure.
   */
  suspend fun forgotPassword(email: String): Result<Unit>

  /**
   * Signs in without an account, as an anonymous user.
   *
   * @return The signed-in user, or the failure.
   */
  suspend fun signInAnonymous(): Result<FirebaseUser>
}
