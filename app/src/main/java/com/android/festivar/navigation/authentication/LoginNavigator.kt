// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.authentication

import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens

/**
 * Where the login can go: to the sign up, to the forgot password screen, or to the events once
 * signed in. The forgot password screen uses it too, to return to the login.
 *
 * @param navController The controller used to navigate.
 */
class LoginNavigator(private val navController: NavHostController) {
  val onSignUpClick = { navController.navigate(AppScreens.SignUp.name) }

  val onForgotPasswordClick = { navController.navigate(AppScreens.ForgotPassword.name) }

  val onReturnToLogin: () -> Unit = {
    navController.popBackStack(AppScreens.Login.name, inclusive = false)
  }

  val onSignedIn = {
    navController.navigate(AppScreens.EventsOverview.name) {
      popUpTo(navController.graph.id) { inclusive = true }
    }
  }
}
