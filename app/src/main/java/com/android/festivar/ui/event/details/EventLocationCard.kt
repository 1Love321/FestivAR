// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.festivar.R
import com.android.festivar.model.map.geometry.EPFL_LOCATION
import com.android.festivar.model.map.geometry.GeoPosition
import com.android.festivar.ui.components.PillStyle
import com.android.festivar.ui.components.StatusPill
import com.android.festivar.ui.components.map.DetailMapCardHeight
import com.android.festivar.ui.components.map.MapCard
import com.android.festivar.ui.components.map.MapPin
import com.android.festivar.ui.components.map.MapPinKind
import com.android.festivar.ui.event.map.EventTaskPin
import com.android.festivar.ui.event.map.EventTaskPinMarkers
import com.android.festivar.ui.event.map.eventTaskPins
import com.android.festivar.ui.event.map.previewEventTasks
import com.android.festivar.ui.theme.AppTheme

/** The gap between the task count pill and the corner of the card. */
private val TaskCountMargin = 12.dp

/** Test tags of [EventLocationCard]. */
object EventLocationCardTestTags {
  /** The task count pill. The clickable card merges it into itself: use the unmerged tree. */
  const val TASK_COUNT = "event_location_card_task_count"
}

/**
 * The pin of an event on one of its maps.
 *
 * @property kind The kind of the pin, which gives its drawing.
 * @property position Where it stands.
 */
internal data class EventMapPin(val kind: MapPinKind, val position: GeoPosition)

/**
 * Gives the pin of an event, for its map card and its full-screen map. It is a pure function
 * because no UI test sees the pins of a map.
 *
 * @param location Where the event is.
 * @return The pin of the event, on [location].
 */
internal fun eventMapPin(location: GeoPosition): EventMapPin =
    EventMapPin(MapPinKind.EVENT, location)

/**
 * The map card of the Event Details screen, centred on [location] with the pin of the event on it
 * and the pins of its tasks, without their titles. The whole card is clickable and opens the
 * full-screen map; the card draws an expand icon, and a pill with the number of tasks on the map in
 * its bottom right corner, away from the Google logo.
 *
 * @param location Where the event is.
 * @param taskPins The pins of the tasks of the event that the user can see.
 * @param taskCount The number of tasks with a location, or `null` to show no pill, for a user who
 *   cannot see the tasks.
 * @param onClick Called when the card is tapped.
 */
@Composable
internal fun EventLocationCard(
    location: GeoPosition,
    taskPins: List<EventTaskPin>,
    taskCount: Int?,
    onClick: () -> Unit,
) {
  val pin = eventMapPin(location)
  MapCard(
      cameraCenter = pin.position,
      modifier = Modifier.fillMaxWidth().height(DetailMapCardHeight),
      onClick = onClick,
      overlay = {
        taskCount?.let {
          StatusPill(
              label = pluralStringResource(R.plurals.event_details_tasks_on_map, it, it),
              style = PillStyle.PLAIN,
              modifier =
                  Modifier.align(Alignment.BottomEnd)
                      .padding(TaskCountMargin)
                      .testTag(EventLocationCardTestTags.TASK_COUNT),
          )
        }
      },
  ) {
    EventTaskPinMarkers(taskPins, event = pin.position, showTitles = false)
    MapPin(pin.position, pin.kind)
  }
}

/** Preview of the card: use "Run Preview on Device", the preview panel cannot draw Google Maps. */
@Preview(showBackground = true)
@Composable
internal fun EventLocationCardPreview() {
  AppTheme {
    Box(Modifier.padding(20.dp)) {
      EventLocationCard(
          location = EPFL_LOCATION,
          taskPins = eventTaskPins(previewEventTasks, canSeeTasks = true),
          taskCount = previewEventTasks.count { it.location != null },
          onClick = {},
      )
    }
  }
}
