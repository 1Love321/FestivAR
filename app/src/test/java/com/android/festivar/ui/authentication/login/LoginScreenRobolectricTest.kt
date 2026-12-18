// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.authentication.login

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.model.authentication.FakeAuthRepository
import com.android.festivar.model.datarepository.DataRepositoryLocal
import com.android.festivar.ui.theme.AppTheme
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/**
 * Unit tests for [LoginScreen] running on Robolectric to ensure code coverage and verify error
 * clearing.
 */
@RunWith(AndroidJUnit4::class)
class LoginScreenRobolectricTest {
  @get:Rule val composeTestRule = createComposeRule()

  /**
   * Breaks if showing the error snackbar and dismissing it does not invoke clearError to remove the
   * error message in the ViewModel.
   */
  @Test
  fun errorSnackbarDismissalClearsErrorInViewModel() {
    val viewModel = LoginViewModel(DataRepositoryLocal(FakeAuthRepository()))
    composeTestRule.setContent {
      AppTheme {
        LoginScreen(
            viewModel = viewModel,
            onSignUpClick = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule
        .onNodeWithTag(LoginScreenTestTags.EMAIL_INPUT)
        .performTextInput("user@example.com")
    composeTestRule.onNodeWithTag(LoginScreenTestTags.PASSWORD_INPUT).performTextInput("secret")
    composeTestRule.onNodeWithTag(LoginScreenTestTags.LOGIN_BUTTON).performClick()

    composeTestRule.onNodeWithTag(LoginScreenTestTags.ERROR_MESSAGE).assertIsDisplayed()
    composeTestRule.onNodeWithText("OK").performClick()

    shadowOf(Looper.getMainLooper()).idle()
    composeTestRule.waitForIdle()

    composeTestRule.runOnIdle { assertEquals(null, viewModel.uiState.value.errorMsg) }
  }

  /**
   * Breaks if tapping Sign in with an empty form leaves the button dead, so that a later tap with
   * real values does not start the sign in.
   */
  @Test
  fun signInWorksAfterAnEmptySubmit() {
    val repository =
        FakeAuthRepository(signInDeferred = CompletableDeferred<Result<FirebaseUser>>())
    val viewModel = LoginViewModel(DataRepositoryLocal(repository))
    composeTestRule.setContent {
      AppTheme { LoginScreen(viewModel = viewModel, onSignUpClick = {}) }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(LoginScreenTestTags.LOGIN_BUTTON).performClick()
    composeTestRule.onNodeWithTag(LoginScreenTestTags.ERROR_MESSAGE).assertIsDisplayed()

    composeTestRule
        .onNodeWithTag(LoginScreenTestTags.EMAIL_INPUT)
        .performTextInput("user@example.com")
    composeTestRule.onNodeWithTag(LoginScreenTestTags.PASSWORD_INPUT).performTextInput("secret")
    composeTestRule.onNodeWithTag(LoginScreenTestTags.LOGIN_BUTTON).performClick()

    composeTestRule.runOnIdle { assertTrue(viewModel.uiState.value.isLoading) }
  }

  /**
   * Breaks if two quick taps on Sign in with real values start more than one sign in, now that the
   * screen has no guard against a double tap and relies on the view model alone.
   */
  @Test
  fun twoTapsOnSignInStartOneSignIn() {
    val repository =
        object : FakeAuthRepository(signInDeferred = CompletableDeferred<Result<FirebaseUser>>()) {
          var signInCalls = 0

          override suspend fun signInWithEmailAndPassword(
              email: String,
              password: String,
          ): Result<FirebaseUser> {
            signInCalls++
            return super.signInWithEmailAndPassword(email, password)
          }
        }
    val viewModel = LoginViewModel(DataRepositoryLocal(repository))
    composeTestRule.setContent {
      AppTheme { LoginScreen(viewModel = viewModel, onSignUpClick = {}) }
    }
    composeTestRule.waitForIdle()
    composeTestRule
        .onNodeWithTag(LoginScreenTestTags.EMAIL_INPUT)
        .performTextInput("user@example.com")
    composeTestRule.onNodeWithTag(LoginScreenTestTags.PASSWORD_INPUT).performTextInput("secret")

    composeTestRule.onNodeWithTag(LoginScreenTestTags.LOGIN_BUTTON).performClick()
    composeTestRule.onNodeWithTag(LoginScreenTestTags.LOGIN_BUTTON).performClick()
    composeTestRule.waitForIdle()

    assertEquals(1, repository.signInCalls)
  }
}
