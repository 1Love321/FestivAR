// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Gemini
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.authentication

/**
 * Thrown when a sign-in or a sign-up fails for a known reason, given by its subclasses.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
open class AuthException(message: String? = null, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Thrown when the email or the password is wrong, or when no usable account has this email.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class InvalidCredentialsException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Thrown when a sign-up is refused because the password is too weak.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class WeakPasswordException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Thrown when a sign-up is refused because another account already uses the email.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class EmailAlreadyUsedException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)

/**
 * Thrown when a sign-in or a sign-up cannot reach the server.
 *
 * @param message The message of the failure, or null.
 * @param cause The exception behind this one, or null.
 */
class NoNetworkException(message: String? = null, cause: Throwable? = null) :
    AuthException(message, cause)
