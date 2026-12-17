// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Gemini
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.authentication

/**
 * The known reason why a sign-in or a sign-up with an email failed, given by its subclasses. The
 * [AuthRepository] returns it in a failed [Result] instead of throwing it.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
open class AuthException(message: String? = null, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Returned when the email or the password of a sign-in is wrong, or when no usable account has this
 * email.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class InvalidCredentialsException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Returned when a sign-up is refused because the password is too weak.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class WeakPasswordException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Returned when a sign-up is refused because another account already uses the email.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class EmailAlreadyUsedException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Returned when a sign-in or a sign-up with an email cannot reach the server.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class NoNetworkException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)
