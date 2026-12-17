// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.authentication

import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens

/**
 * Where the sign up screen can go: back to the login, or to the events once the account is created.
 *
 * @param navController The controller used to navigate.
 */
class SignUpNavigator(private val navController: NavHostController) {
  // Also used for the back button as the only way to come to the sign up screen is from the login
  // screen.
  val onSignInClick: () -> Unit = {
    navController.popBackStack(AppScreens.Login.name, inclusive = false)
  }

  val onBackClick: () -> Unit = onSignInClick

  val onSignUpSuccess: () -> Unit = {
    navController.navigate(AppScreens.EventsOverview.name) {
      popUpTo(navController.graph.id) { inclusive = true }
    }
  }
}
