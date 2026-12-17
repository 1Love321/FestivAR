// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.authentication.signup

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.festivar.R
import com.android.festivar.model.authentication.AuthRepository
import com.android.festivar.model.authentication.EmailAlreadyUsedException
import com.android.festivar.model.authentication.NoNetworkException
import com.android.festivar.model.authentication.WeakPasswordException
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.ui.authentication.checkPassword
import com.android.festivar.ui.authentication.isEmailValid
import com.android.festivar.ui.authentication.isPasswordValid
import com.android.festivar.ui.components.forms.CREDENTIAL_MAX_LENGTH
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State displayed by the sign up screen.
 *
 * @property isLoading Whether a sign up is running.
 * @property isAuthenticated Whether the account is created, so the screen leaves.
 * @property errorMsg The string resource of the last failure, or null.
 * @property password The password as typed.
 * @property confirmPassword The password typed a second time.
 * @property email The email as typed. It is sent trimmed.
 */
data class SignUpUIState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    @StringRes val errorMsg: Int? = null,
    val password: String = "",
    val confirmPassword: String = "",
    val email: String = "",
) {
  /**
   * Whether the form can be sent: the trimmed email and the passwords are valid and within
   * [CREDENTIAL_MAX_LENGTH], the two passwords are the same, and no sign up is running.
   */
  val canSubmit: Boolean
    get() =
        isPasswordValid(password) &&
            isPasswordValid(confirmPassword) &&
            password.length <= CREDENTIAL_MAX_LENGTH &&
            confirmPassword.length <= CREDENTIAL_MAX_LENGTH &&
            email.trim().length <= CREDENTIAL_MAX_LENGTH &&
            isEmailValid(email.trim()) &&
            password == confirmPassword &&
            !isLoading
}

/**
 * Holds the form of the sign up screen and creates the account.
 *
 * @param dataRepository Gives the [AuthRepository] used to sign up.
 */
class SignUpViewModel(private val dataRepository: DataRepository) : ViewModel() {

  private val authRepository: AuthRepository = dataRepository.authRepository
  private val _uiState = MutableStateFlow(SignUpUIState())
  /** Observable state for the sign up screen. */
  val uiState: StateFlow<SignUpUIState> = _uiState.asStateFlow()

  /**
   * Updates the email.
   *
   * @param email The email as typed.
   */
  fun updateEmail(email: String) {
    _uiState.update { it.copy(email = email) }
  }

  /**
   * Updates the password.
   *
   * @param password The password as typed.
   */
  fun updatePassword(password: String) {
    _uiState.update { it.copy(password = password) }
  }

  /**
   * Updates the confirmation of the password.
   *
   * @param confirmPassword The password typed a second time.
   */
  fun updateConfirmPassword(confirmPassword: String) {
    _uiState.update { it.copy(confirmPassword = confirmPassword) }
  }

  /** Clears the current authentication error. */
  fun clearError() {
    _uiState.update { it.copy(errorMsg = null) }
  }

  /**
   * Creates an account and signs the user in. An email or a password that is not valid only sets an
   * error, and nothing happens while a sign up runs. The confirmation of the password is not
   * checked here but by [SignUpUIState.canSubmit].
   *
   * @param email The email of the account. It is sent trimmed.
   * @param password The password of the account.
   */
  fun signUp(
      email: String,
      password: String,
  ) {
    if (_uiState.value.isLoading) return
    val normalizedEmail = email.trim()
    if (normalizedEmail.isEmpty()) {
      _uiState.update { it.copy(errorMsg = R.string.auth_signup_failed) }
      return
    }
    if (normalizedEmail.length > CREDENTIAL_MAX_LENGTH) {
      _uiState.update { it.copy(errorMsg = R.string.auth_signup_failed) }
      return
    }
    if (!isEmailValid(normalizedEmail)) {
      _uiState.update { it.copy(errorMsg = R.string.auth_signup_failed) }
      return
    }
    val passwdChk = checkPassword(password)
    if (passwdChk != null) {
      _uiState.update { it.copy(errorMsg = R.string.auth_weak_password) }
      return
    }
    if (password.length > CREDENTIAL_MAX_LENGTH) {
      _uiState.update { it.copy(errorMsg = R.string.auth_signup_failed) }
      return
    }

    while (true) {
      val state = _uiState.value
      if (state.isLoading) return
      if (_uiState.compareAndSet(state, state.copy(isLoading = true, errorMsg = null))) break
    }
    viewModelScope.launch {
      val result =
          try {
            authRepository.signUpWithEmailAndPassword(
                email = normalizedEmail,
                password = password,
            )
          } catch (e: CancellationException) {
            _uiState.update { it.copy(isLoading = false) }
            throw e
          } catch (e: Exception) {
            Result.failure(e)
          }
      _uiState.update { state ->
        result.fold(
            onSuccess = { state.copy(isLoading = false, isAuthenticated = true) },
            onFailure = { state.copy(isLoading = false, errorMsg = it.signUpErrorMessage()) },
        )
      }
    }
  }

  @StringRes
  private fun Throwable.signUpErrorMessage(): Int =
      when (this) {
        is EmailAlreadyUsedException -> R.string.auth_email_already_used
        is WeakPasswordException -> R.string.auth_weak_password
        is NoNetworkException -> R.string.auth_no_network
        else -> R.string.auth_signup_failed
      }
}
