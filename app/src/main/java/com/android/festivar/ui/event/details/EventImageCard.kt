// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.android.festivar.R
import com.android.festivar.ui.components.states.ImageFailure
import com.android.festivar.ui.components.states.ImageLoading
import com.android.festivar.ui.theme.isDark
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder

/** The height of the image on the details page. */
private val ImageHeight = 180.dp

/** The space between the close button and the corner of the full screen image. */
private val CloseButtonPadding = 8.dp

/**
 * The image of an event on its details page, which opens full screen when tapped. Shows a spinner
 * while it loads and a warning if it cannot be loaded, and then it does not open. Draws nothing
 * without an image.
 *
 * @param imageUrl where the image is loaded from, blank for an event without one.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
internal fun EventImageCard(imageUrl: String) {
  if (imageUrl.isBlank()) return
  var isFullScreen by rememberSaveable { mutableStateOf(false) }
  val background = MaterialTheme.colorScheme.outlineVariant
  // The warning is on screen exactly while the image is failed
  var hasFailed by remember(imageUrl) { mutableStateOf(false) }
  // Glide restarts the load when its placeholders change, so they are remembered: new ones each
  // time
  // the warning flips hasFailed would reload the image for ever
  val loading =
      remember(background) {
        placeholder {
          ImageLoading(
              Modifier.fillMaxSize()
                  .background(background)
                  .testTag(EventDetailsScreenTestTags.EVENT_IMAGE_LOADING)
          )
        }
      }
  val failure =
      remember(background, imageUrl) {
        placeholder {
          DisposableEffect(Unit) {
            hasFailed = true
            onDispose { hasFailed = false }
          }
          ImageFailure(
              Modifier.fillMaxSize()
                  .background(background)
                  .testTag(EventDetailsScreenTestTags.EVENT_IMAGE_FAILED)
          )
        }
      }
  // The click is on a box around the image: a changing modifier on the image itself restarts its
  // load, and the box changes each time the warning shows or goes
  Box(
      Modifier.fillMaxWidth()
          .height(ImageHeight)
          .clickable(
              enabled = !hasFailed,
              onClickLabel = stringResource(R.string.event_details_open_image),
              role = Role.Button,
          ) {
            isFullScreen = true
          }
          .testTag(EventDetailsScreenTestTags.EVENT_IMAGE)
  ) {
    GlideImage(
        model = imageUrl,
        contentDescription = stringResource(R.string.event_details_image),
        contentScale = ContentScale.Crop,
        loading = loading,
        failure = failure,
        modifier = Modifier.fillMaxSize(),
    )
  }
  if (isFullScreen) {
    FullScreenImage(imageUrl = imageUrl, onClose = { isFullScreen = false })
  }
}

/** The whole image on the background of the theme, over the screen, with a button to close it. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun FullScreenImage(imageUrl: String, onClose: () -> Unit) {
  Dialog(
      onDismissRequest = onClose,
      properties =
          DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    val colors = MaterialTheme.colorScheme
    // The bars are over the background of the theme, so their icons contrast with it
    val hasDarkIcons = !colors.isDark()
    val view = LocalView.current
    SideEffect {
      val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
      WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = hasDarkIcons
        isAppearanceLightNavigationBars = hasDarkIcons
      }
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
      GlideImage(
          model = imageUrl,
          contentDescription = stringResource(R.string.event_details_image),
          contentScale = ContentScale.Fit,
          loading = placeholder { ImageLoading(Modifier.fillMaxSize(), color = colors.onSurface) },
          failure = placeholder { ImageFailure(Modifier.fillMaxSize(), color = colors.onSurface) },
          modifier = Modifier.fillMaxSize().testTag(EventDetailsScreenTestTags.FULL_SCREEN_IMAGE),
      )
      IconButton(
          onClick = onClose,
          modifier =
              Modifier.statusBarsPadding()
                  .padding(CloseButtonPadding)
                  .testTag(EventDetailsScreenTestTags.CLOSE_IMAGE_BUTTON),
      ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.event_details_close_image),
            tint = colors.onSurface,
        )
      }
    }
  }
}
