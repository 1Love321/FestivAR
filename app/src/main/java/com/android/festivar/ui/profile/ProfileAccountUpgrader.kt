// Co-authored by Copilot
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.festivar.R
import com.android.festivar.ui.authentication.login.EmailLoginForm
import com.android.festivar.ui.authentication.login.LoginScreenTestTags
import com.android.festivar.ui.authentication.login.SignInButton
import com.android.festivar.ui.components.layout.OrSeparator

/** Padding below the error snackbar in the upgrade sheet. */
private val SnackbarBottomPadding = 8.dp

/** Outer padding of the upgrade sheet content. */
private val SheetContentPadding = 24.dp

/** Inner padding of the upgrade sheet content. */
private val SheetContentInnerPadding = 12.dp

/** Padding around the separator between the upgrade options. */
private val SeparatorPadding = 12.dp

/**
 * The bottom sheet where a guest turns their account into a full one, with the error snackbar over
 * its [UpgradeBottomSheetContent].
 *
 * @param onUpgradeCancel Called when the user dismisses the sheet.
 * @param sheetState The state of the sheet, kept by the caller.
 * @param uiState The state of the profile screen, which holds the fields of the sheet.
 * @param onEmailChange Called with the new email when the user types in its field.
 * @param onPasswordChange Called with the new password when the user types in its field.
 * @param onLoginClick Called when the user upgrades with the email and the password.
 * @param onTogglePasswordVisibility Called when the user shows or hides the password.
 * @param onGoogleUpgrade Called when the user upgrades with Google.
 * @param snackbarHostState Holds the error to show in the sheet.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun UpgradeBottomSheet(
    onUpgradeCancel: () -> Unit,
    sheetState: SheetState,
    uiState: ProfileUIState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onGoogleUpgrade: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
  ModalBottomSheet(
      onDismissRequest = onUpgradeCancel,
      sheetState = sheetState,
      modifier = Modifier.testTag(ProfileScreenTestTags.UPGRADE_SHEET),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      UpgradeBottomSheetContent(
          uiState = uiState,
          onEmailChange = onEmailChange,
          onPasswordChange = onPasswordChange,
          onLoginClick = onLoginClick,
          onTogglePasswordVisibility = onTogglePasswordVisibility,
          onGoogleUpgrade = onGoogleUpgrade,
      )
      ProfileErrorSnackbar(
          snackbarHostState = snackbarHostState,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = SnackbarBottomPadding),
      )
    }
  }
}

/**
 * The content of the upgrade sheet: the email and password form, then the Google button.
 *
 * @param uiState The state of the profile screen, which holds the fields of the sheet.
 * @param onEmailChange Called with the new email when the user types in its field.
 * @param onPasswordChange Called with the new password when the user types in its field.
 * @param onLoginClick Called when the user upgrades with the email and the password.
 * @param onTogglePasswordVisibility Called when the user shows or hides the password.
 * @param onGoogleUpgrade Called when the user upgrades with Google.
 */
@Composable
fun UpgradeBottomSheetContent(
    uiState: ProfileUIState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onGoogleUpgrade: () -> Unit,
) {
  Column(
      modifier =
          Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(SheetContentPadding)
              .padding(horizontal = SheetContentInnerPadding, vertical = SheetContentInnerPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    EmailLoginForm(
        email = uiState.email,
        password = uiState.password,
        isLoading = uiState.isLoading,
        isPasswordVisible = uiState.isPasswordVisible,
        onEmailChange = onEmailChange,
        onPasswordChange = onPasswordChange,
        onLoginClick = onLoginClick,
        onTogglePasswordVisibility = onTogglePasswordVisibility,
        modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        buttonText = stringResource(R.string.profile_upgrade),
    )

    OrSeparator(Modifier.padding(horizontal = SeparatorPadding, vertical = SeparatorPadding))

    SignInButton(
        onClick = onGoogleUpgrade,
        enabled = !uiState.isLoading,
        showGoogle = true,
        text = stringResource(R.string.login_continue_with_google),
        modifier = Modifier.testTag(LoginScreenTestTags.GOOGLE_BUTTON),
    )
  }
}
