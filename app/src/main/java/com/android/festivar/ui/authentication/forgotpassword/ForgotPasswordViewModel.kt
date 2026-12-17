// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.authentication.forgotpassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.festivar.model.authentication.AuthRepository
import com.android.festivar.model.datarepository.DataRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State displayed by the forgot-password screen.
 *
 * @property email The email as typed.
 * @property isLoading Whether a request is running.
 * @property isRequestSuccessful Whether the last request succeeded. It is false again once the
 *   email is edited.
 * @property error What went wrong with the last request, or null.
 */
data class ForgotPasswordUIState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isRequestSuccessful: Boolean = false,
    val error: ForgotPasswordError? = null,
)

/** What can go wrong with a password reset request. */
enum class ForgotPasswordError {
  EMPTY_EMAIL,
  REQUEST_FAILED,
}

/**
 * Handles password reset requests for the forgot-password screen.
 *
 * Checks that the entered email is not blank, then asks for a reset email to be sent to its trimmed
 * value. The format of the email is not checked.
 *
 * @param dataRepository Gives the [AuthRepository] used to send the password reset email.
 */
class ForgotPasswordViewModel(
    private val dataRepository: DataRepository,
) : ViewModel() {
  private val authRepository: AuthRepository = dataRepository.authRepository
  private val _uiState = MutableStateFlow(ForgotPasswordUIState())

  /** Observable state for the forgot-password screen. */
  val uiState: StateFlow<ForgotPasswordUIState> = _uiState.asStateFlow()

  /**
   * Updates the email and clears previous feedback.
   *
   * @param email The email as typed.
   */
  fun updateEmail(email: String) {
    _uiState.update { it.copy(email = email, isRequestSuccessful = false, error = null) }
  }

  /**
   * Sends a password reset email to the entered address. Does nothing while a request runs, and
   * after a successful one until the email is edited. A blank email only sets
   * [ForgotPasswordError.EMPTY_EMAIL].
   */
  fun sendPasswordResetEmail() {
    val state = _uiState.value
    if (state.isLoading || state.isRequestSuccessful) return
    if (state.email.isBlank()) {
      _uiState.update { it.copy(error = ForgotPasswordError.EMPTY_EMAIL) }
      return
    }

    _uiState.update { it.copy(isLoading = true, isRequestSuccessful = false, error = null) }
    viewModelScope.launch {
      val result =
          try {
            authRepository.forgotPassword(state.email.trim())
          } catch (cancellation: CancellationException) {
            throw cancellation
          } catch (exception: Exception) {
            Result.failure(exception)
          }
      _uiState.update { currentState ->
        result.fold(
            onSuccess = { currentState.copy(isLoading = false, isRequestSuccessful = true) },
            onFailure = {
              currentState.copy(isLoading = false, error = ForgotPasswordError.REQUEST_FAILED)
            },
        )
      }
    }
  }
}
