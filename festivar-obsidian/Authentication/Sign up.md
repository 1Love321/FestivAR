---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, authentication]
area: Authentication
---
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Sign up

The sign-up screen lets a person create an account with an email and a password. It is open to anybody who reaches it from [[Log in]]; there is no role check. The new account gets a `User` profile whose name and surname are generated from the email address.

## Behaviour

**How the screen is reached**

From [[Log in]], with the "Create an account" text button. The bottom navigation bar is not shown.

**Filling the form**

1. The screen shows the title "Create an account", the description "Your organizer adds you to an event by code once you are in.", then three fields: "Email", "Password" and "Confirm password". Each is limited to `CREDENTIAL_MAX_LENGTH` = 320 characters.
2. Both password fields are hidden by default. Each has an eye icon; both icons toggle the same flag, so the two fields are shown or hidden together. Content descriptions: "Show password" / "Hide password" on the first field, "Show confirmation password" / "Hide confirmation password" on the second.
3. While the email is not empty and, once trimmed, not valid, the error "Enter a valid email address." is shown under the email field.
4. Under the fields the hint "8 characters or more." is always shown.
5. When the confirmation is not empty and differs from the password, the error "Passwords do not match" is shown under the hint.

**Validation**

The "Create account" button is enabled only when `SignUpUIState.canSubmit` is true, that is when all of these hold:

- the password has at least 8 characters (`MIN_PASSWORD_LENGTH` in `AuthHelpers.kt`);
- the confirmation has at least 8 characters;
- the trimmed email is not blank and matches the `EMAIL_ADDRESS` pattern of `AuthHelpers.kt`: 1 to 256 characters among letters, digits and `+ . _ % -`, then `@`, then a domain label of 1 to 65 letters, digits or hyphens starting with a letter or digit, then one or more `.label` parts of 1 to 26 characters;
- the trimmed email, the password and the confirmation have at most `CREDENTIAL_MAX_LENGTH` characters each;
- the password equals the confirmation;
- no sign-up is running.

The Done key of the keyboard in the confirmation field submits the form when `canSubmit` is true and the app is online, like the button.

**Offline**

The screen reads `LocalIsOnline`. Offline, the "Create account" button is disabled with "Needs a connection." (`offline_needs_server`) under it, and the Done key does nothing. The "Sign in" button of the footer and the back arrow stay enabled, the typed text is kept, and the button is enabled again by itself when the connection is back. `canSubmit` does not depend on the connection.

**Submitting**

1. Tapping "Create account" calls `SignUpViewModel.signUp(uiState.email, uiState.password)`.
2. The ViewModel checks the email and the password again. A password shorter than 8 characters sets the error "Password must be at least 8 characters"; a blank, invalid or too long email or a too long password sets "Unable to sign up. Please try again." (not reachable from the button, which is disabled in these cases).
3. While the call runs, `isLoading` is true: the button is disabled and shows a spinner instead of its text. The three fields, the visibility toggles, the back arrow and the footer's "Sign in" button are disabled too, and system back does nothing (see [[Form back handling]]). After a failure everything is enabled again and the error is shown.
4. The email is trimmed and `AuthRepository.signUpWithEmailAndPassword` is called.
5. On success `isAuthenticated` becomes true and the screen calls `onSignUpSuccess`, which opens the events overview and clears the back stack. The user is signed in; there is no email verification step.
6. On failure the snackbar shows "Email already used", "Password must be at least 8 characters" (a password refused by Firebase as too weak), "No network connection", or "Unable to sign up. Please try again." for any other cause.

**Errors**

Errors are shown in a `NoticeSnackbar` with an "OK" action. After the snackbar closes the screen calls `SignUpViewModel.clearError()`. Editing a field does not clear the error.

The messages are the `auth_*` string resources of `strings.xml`, translated in French.

**Leaving**

- The back arrow at the top (content description "Back") and the "Sign in" button of the footer ("Already have an account?") both return to [[Log in]], and so does system back. None of them works while a sign-up runs.
- When at least one field is not empty, each of them first opens the discard dialog "Discard sign-up details?" / "Your email and password will be cleared if you leave this screen." with "Discard" (leaves) and "Keep editing" (closes the dialog).

**Terms**

The text "By continuing you accept the terms and the privacy notice. Your phone number, if you add one later, is only shown to organizers." is shown under the button. It is plain text: there is no link and no checkbox.

## Screen

File `app/src/main/java/com/android/festivar/ui/authentication/signup/SignUpScreen.kt`.

- `SignUpScreen(modifier, viewModel, onSignInClick = {}, onBackClick = {}, onSignUpSuccess = {})`: wraps its content in `FormBackHandling` (`isSaving` is `uiState.isLoading`, `discard` is a `FormDiscard` that asks when a field is not empty). The top bar arrow and the footer button both go through its `requestBack`; the `pendingExit` state remembers which callback to run when the user leaves, `onBackClick` or `onSignInClick`. It disables the fields, toggles, back arrow and footer button while `isLoading`. It collects `viewModel.uiState`, owns the `SnackbarHostState` and the `isPasswordVisible` flag (`remember`, so it is reset by a configuration change), and holds two `LaunchedEffect`s: one keyed on `uiState.errorMsg` (show the snackbar, then `clearError()`), one keyed on `uiState.isAuthenticated` (call `onSignUpSuccess()`).
- Layout: a `Scaffold` whose `bottomBar` is `SignUpFooter` and whose content is a vertically scrollable `Column` with 20 dp horizontal padding (`ScreenSidePadding`). From top to bottom:
  1. `SignUpTopBar`: the shared `FestivarBackButton`;
  2. `SignUpHeader`: title and description;
  3. `SignUpFields`: `SignUpEmailField` (email keyboard, IME action Next), the email error (`FestivarFieldError`), two `PasswordTextField`s (IME actions Next and Done), the hint and the mismatch error;
  4. `SignUpButton`, in `OnlineOnly`: a `FestivarPrimaryButton` "Create account", 52 dp high, whose taps go through `rememberActionGuard`. It is given the text "Signing up…" while `isLoading`, but the button then shows its spinner and no text;
  5. `SignUpTerms`;
  6. in the bottom bar, `SignUpFooter`: "Already have an account?" and the "Sign in" text button.
- All the sub-composables are private.

Shared components from `ui/components`: `FestivarPrimaryButton`, `rememberActionGuard` (`actions`), `FestivarTextField`, `FestivarFieldError`, `CREDENTIAL_MAX_LENGTH` and `FormBackHandling` (`forms`), `FestivarBackButton` and `ScreenSidePadding` (`layout`), `OnlineOnly` (`offline`), `NoticeSnackbar` (`states`). See [[Shared components]].

Test tags, in the public object `SignUpScreenTestTags`: `ERROR_MESSAGE` ("errorMessage", on the snackbar), `CREATE_ACC_TITLE` ("createAccTitle"), `EMAIL_FIELD` ("emailField"), `PASS_FIELD` ("passField"), `PASS_CONFIRM_FIELD` ("passConfirmField"), `PASSWORD_MISMATCH_ERROR` ("passwordMismatchError"), `EMAIL_ERROR` ("emailError"), `SIGNUP_BUTTON` ("signUpButton"), `LOGIN_NOW_BUTTON` ("loginNowButton"), `DISCARD_CONFIRM_BUTTON` ("discardSignUpConfirmButton"), `DISCARD_CANCEL_BUTTON` ("discardSignUpCancelButton").

## ViewModel

`SignUpViewModel(dataRepository: DataRepository)` in `SignUpViewModel.kt`. It reads `dataRepository.authRepository` (an `AuthRepository`) and uses nothing else from the `DataRepository`.

`SignUpUIState`:

| Field | Default | Meaning |
|---|---|---|
| `isLoading` | `false` | A sign-up call is running. |
| `isAuthenticated` | `false` | Set to true after a successful sign-up; the screen then navigates away. |
| `errorMsg` | `null` | String resource of the message to show in the snackbar. |
| `password` | `""` | Text of the password field. |
| `confirmPassword` | `""` | Text of the confirmation field. |
| `email` | `""` | Text of the email field. |
| `canSubmit` (computed) | | `isPasswordValid(password) && isPasswordValid(confirmPassword) && isEmailValid(email.trim()) && password == confirmPassword && !isLoading`, with the trimmed email, the password and the confirmation each within `CREDENTIAL_MAX_LENGTH`. |

State is exposed as `uiState: StateFlow<SignUpUIState>`.

Public functions:

- `updateEmail(email)`, `updatePassword(password)`, `updateConfirmPassword(confirmPassword)`: store the text. They do not touch `errorMsg`.
- `clearError()`: sets `errorMsg` to null.
- `signUp(email, password)`: returns if `isLoading`; trims the email; sets `errorMsg = R.string.auth_signup_failed` and returns if the email is empty, over `CREDENTIAL_MAX_LENGTH` or not valid, or if the password is over that limit; sets `R.string.auth_weak_password` and returns if `checkPassword(password)` refuses it; otherwise atomically sets `isLoading = true, errorMsg = null` and, in `viewModelScope`, calls `authRepository.signUpWithEmailAndPassword` with the trimmed email. Success sets `isLoading = false, isAuthenticated = true`; failure sets `isLoading = false` and `errorMsg` from the private `signUpErrorMessage()`: `auth_email_already_used` for `EmailAlreadyUsedException`, `auth_weak_password` for `WeakPasswordException`, `auth_no_network` for `NoNetworkException`, else `auth_signup_failed`. A cancellation resets `isLoading` and is rethrown. The function takes the email and the password as parameters instead of reading them from the state, and it does not check the confirmation itself: that rule is only enforced through `canSubmit` on the button.

Validation helpers, in `ui/authentication/AuthHelpers.kt`:

- `isEmailValid(email): Boolean`: not blank and a full match of the `EMAIL_ADDRESS` pattern.
- `checkPassword(password): Int?`: null when the length is at least `MIN_PASSWORD_LENGTH` (8), else the string resource `R.string.auth_weak_password`.
- `isPasswordValid(password): Boolean`: `checkPassword(password) == null`.

## Model

- `AuthRepository.signUpWithEmailAndPassword(email, password): Result<FirebaseUser>`.
- In `AuthRepositoryFirebase`, when nobody is signed in, it creates the Firebase Auth account, then adds `User(uid, email).withNamesFromEmail()` to the Firestore collection `users`. If writing the `User` fails, the new Firebase Auth account is deleted and the call fails.
- When the current user is anonymous, the same method links the email credential to the anonymous account instead (same uid). This path is used by the profile screen, see [[Profile and users]].

The details are in [[Authentication model]].

## Navigation

- Route: `AppScreens.SignUp.name`, no arguments, registered in `authGraph` (`AuthNavGraph.kt`) with `viewModel { SignUpViewModel(dataRepository) }`.
- Reached only from [[Log in]] (`LoginNavigator.onSignUpClick`).
- Callbacks come from `SignUpNavigator(navController)`:
  - `onSignInClick`: `popBackStack(AppScreens.Login.name, inclusive = false)`;
  - `onBackClick`: the same lambda as `onSignInClick`;
  - `onSignUpSuccess`: `navigate(AppScreens.EventsOverview.name)` with `popUpTo(navController.graph.id) { inclusive = true }`.

## Files

- `app/src/main/java/com/android/festivar/ui/authentication/signup/SignUpScreen.kt`
- `app/src/main/java/com/android/festivar/ui/authentication/signup/SignUpViewModel.kt`
- `app/src/main/java/com/android/festivar/ui/authentication/AuthHelpers.kt`
- `app/src/main/java/com/android/festivar/navigation/authentication/SignUpNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/authentication/AuthNavGraph.kt`
- `app/src/main/res/values/strings_signup.xml` and `values-fr/strings_signup.xml`
- `app/src/main/res/values/strings.xml` (`auth_*` error messages, "Discard", "Keep editing")

## Related

- [[Authentication]]
- [[Log in]]
- [[Authentication model]]
- [[Events]] (destination after sign-up)
- [[Profile and users]] (the generated name and surname, upgrade of an anonymous account)
- [[Shared components]]
- [[Form back handling]]
