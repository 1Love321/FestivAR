// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import com.android.festivar.R
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.geometry.EPFL_LOCATION
import com.android.festivar.model.map.geometry.GeoPosition
import com.android.festivar.model.task.Task
import com.android.festivar.ui.components.map.MapPin
import com.android.festivar.ui.components.map.MapPinKind
import com.android.festivar.ui.components.map.footprint
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.currentCameraPositionState

/** Test tags of the maps of an event. */
object EventMapTestTags {
  const val TASK_GROUP = "event_map_task_group"
  const val CHIP_OPEN = "event_map_chip_open"
  const val CHIP_MINE = "event_map_chip_mine"
  const val CHIP_ALL = "event_map_chip_all"
}

/**
 * The pin of one task on a map of its event.
 *
 * @property taskId The id of the task.
 * @property title The title of the task.
 * @property position Where the task is.
 */
internal data class EventTaskPin(val taskId: String, val title: String, val position: GeoPosition)

/**
 * Gives the task pins of a map of an event.
 *
 * @param tasks The tasks of the event.
 * @param canSeeTasks Whether the user is allowed to see them.
 * @return One pin for each of the [tasks] that has a location, and none for a user who cannot see
 *   the tasks.
 */
internal fun eventTaskPins(tasks: List<Task>, canSeeTasks: Boolean): List<EventTaskPin> =
    if (!canSeeTasks) emptyList()
    else
        tasks.mapNotNull { task ->
          task.location?.let { EventTaskPin(task.taskId, task.title, it.position) }
        }

/**
 * Gives the label of the marker that stands for some pins.
 *
 * @param pins The pins, at least one.
 * @param showTitles Whether the map shows labels.
 * @return The title of a task alone, the number of tasks of a group, and `null` without labels.
 */
@Composable
internal fun taskPinLabel(pins: List<EventTaskPin>, showTitles: Boolean): String? =
    when {
      !showTitles -> null
      pins.size == 1 -> pins.single().title
      else -> pluralStringResource(R.plurals.event_map_task_group, pins.size, pins.size)
    }

/**
 * Tags the image of a marker when it stands for a group.
 *
 * @param count The number of tasks of the marker.
 * @return This modifier, with the tag [EventMapTestTags.TASK_GROUP] when there are several tasks.
 */
internal fun Modifier.taskGroupTag(count: Int): Modifier =
    if (count > 1) testTag(EventMapTestTags.TASK_GROUP) else this

/**
 * The markers of the tasks on a map of their event. The pins that would overlap at the zoom of the
 * map are drawn as one: see [groupTaskPins].
 *
 * @param pins The pins of the tasks.
 * @param event Where the pin of the event is.
 * @param showTitles Whether each marker has its label, see [taskPinLabel].
 * @param onPinTap Called with the ids of the tasks of a tapped pin. With none (`null`), a pin
 *   behaves as any marker of Google Maps.
 */
@Composable
@GoogleMapComposable
internal fun EventTaskPinMarkers(
    pins: List<EventTaskPin>,
    event: GeoPosition,
    showTitles: Boolean,
    onPinTap: ((taskIds: Set<String>) -> Unit)? = null,
) {
  val camera = currentCameraPositionState
  // Derived, so that moving the map without zooming or turning it does not group the pins again
  val zoom by remember(camera) { derivedStateOf { camera.position.zoom } }
  val bearing by remember(camera) { derivedStateOf { camera.position.bearing } }
  val groups =
      groupTaskPins(
          pins = pins,
          event = event,
          zoom = zoom,
          bearing = bearing,
          pinFootprint = MapPinKind.TASK.footprint,
      )
  groups.forEach { group ->
    // Keyed by task, so that a marker is not reused for another task after a reload
    key(group.pins.first().taskId) {
      MapPin(
          group.position,
          MapPinKind.TASK,
          modifier = Modifier.taskGroupTag(group.pins.size),
          title = taskPinLabel(group.pins, showTitles),
          onClick = onPinTap?.let { { it(group.taskIds) } },
      )
    }
  }
}

/** A task of the previews, placed [north] and [east] degrees away from EPFL. */
private fun previewTask(id: String, title: String, north: Double, east: Double) =
    Task(
        taskId = id,
        eventId = "preview",
        title = title,
        location =
            Location(
                title,
                GeoPosition(EPFL_LOCATION.latitude + north, EPFL_LOCATION.longitude + east),
            ),
        ownerId = "preview",
    )

/**
 * Tasks around EPFL for the previews of the maps of an event: close enough to show on the map card,
 * two of them close together, and one with a title long enough to be cut.
 */
internal val previewEventTasks =
    listOf(
        previewTask("power", "Run power to stage", north = 0.0006, east = 0.0008),
        previewTask("lights", "Hang the lights", north = 0.0006, east = 0.0009),
        previewTask("bar", "Set up the bar by the main stage", north = -0.0007, east = -0.0018),
    )
