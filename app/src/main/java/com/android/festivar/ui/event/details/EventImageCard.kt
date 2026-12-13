// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * while it loads and a warning if it cannot be loaded. Draws nothing without an image.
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
  GlideImage(
      model = imageUrl,
      contentDescription = stringResource(R.string.event_details_image),
      contentScale = ContentScale.Crop,
      loading = placeholder { ImageLoading(Modifier.fillMaxSize().background(background)) },
      failure = placeholder { ImageFailure(Modifier.fillMaxSize().background(background)) },
      modifier =
          modifier
              .fillMaxWidth()
              .height(ImageHeight)
              .clickable { isFullScreen = true }
              .testTag(EventDetailsScreenTestTags.EVENT_IMAGE),
  )
  if (isFullScreen) {
    FullScreenImage(imageUrl = imageUrl, onClose = { isFullScreen = false })
  }
}

/**
 * The whole image on black, over the screen, with a button to close it. It zooms with a pinch or a
 * double tap, and moves with a drag while zoomed.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun FullScreenImage(imageUrl: String, onClose: () -> Unit) {
  var zoom by remember { mutableStateOf(Zoom()) }
  Dialog(
      onDismissRequest = onClose,
      properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
      GlideImage(
          model = imageUrl,
          contentDescription = stringResource(R.string.event_details_image),
          contentScale = ContentScale.Fit,
          loading = placeholder { ImageLoading(Modifier.fillMaxSize()) },
          failure = placeholder { ImageFailure(Modifier.fillMaxSize()) },
          modifier =
              Modifier.fillMaxSize()
                  .testTag(EventDetailsScreenTestTags.FULL_SCREEN_IMAGE)
                  .pointerInput(Unit) {
                    detectTransformGestures { _, pan, pinch, _ ->
                      zoom = zoom.transformedBy(pinch, pan, size)
                    }
                  }
                  .pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = zoom.toggled() }) }
                  .graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                  },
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
