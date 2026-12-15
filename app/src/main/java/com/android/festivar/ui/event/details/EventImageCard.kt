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
import androidx.compose.ui.graphics.Color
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
 * @param modifier applied to the image on the page.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
internal fun EventImageCard(imageUrl: String, modifier: Modifier = Modifier) {
  if (imageUrl.isBlank()) return
  var isFullScreen by rememberSaveable { mutableStateOf(false) }
  val background = MaterialTheme.colorScheme.outlineVariant
  // The warning is on screen exactly while the image is failed
  var hasFailed by remember(imageUrl) { mutableStateOf(false) }
  GlideImage(
      model = imageUrl,
      contentDescription = stringResource(R.string.event_details_image),
      contentScale = ContentScale.Crop,
      loading =
          placeholder {
            ImageLoading(
                Modifier.fillMaxSize()
                    .background(background)
                    .testTag(EventDetailsScreenTestTags.EVENT_IMAGE_LOADING)
            )
          },
      failure =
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
          },
      modifier =
          modifier
              .fillMaxWidth()
              .height(ImageHeight)
              .clickable(
                  enabled = !hasFailed,
                  onClickLabel = stringResource(R.string.event_details_open_image),
                  role = Role.Button,
              ) {
                isFullScreen = true
              }
              .testTag(EventDetailsScreenTestTags.EVENT_IMAGE),
  )
  if (isFullScreen) {
    FullScreenImage(imageUrl = imageUrl, onClose = { isFullScreen = false })
  }
}

/** The whole image on black, over the screen, with a button to close it. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun FullScreenImage(imageUrl: String, onClose: () -> Unit) {
  Dialog(
      onDismissRequest = onClose,
      properties =
          DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    // The bars are over black in both themes, so their icons are light
    val view = LocalView.current
    SideEffect {
      val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
      WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
      }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
      GlideImage(
          model = imageUrl,
          contentDescription = stringResource(R.string.event_details_image),
          contentScale = ContentScale.Fit,
          loading = placeholder { ImageLoading(Modifier.fillMaxSize(), color = Color.White) },
          failure = placeholder { ImageFailure(Modifier.fillMaxSize(), color = Color.White) },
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
            tint = Color.White,
        )
      }
    }
  }
}
