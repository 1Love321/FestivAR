// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.location

import android.util.Log
import com.android.festivar.R
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.role.Permission
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.geometry.EPFL_LOCATION
import com.android.festivar.model.map.geometry.GeoPosition
import com.android.festivar.ui.components.map.LOCATION_TIMEOUT_MS
import com.android.festivar.ui.components.map.LocationUiState
import com.android.festivar.ui.components.map.LocationViewModel
import com.android.festivar.ui.event.checkStoredEventOnSaveFailed
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout

private const val LOG_TAG = "EventLocationViewModel"

/**
 * Holds the state of the position screen of an event, where a member with
 * [Permission.CAN_EDIT_EVENT] chooses its place. The permission is checked when loading and again
 * when saving. The app has no such screen yet: only the one of a task exists.
 *
 * @param eventId The event to place.
 * @param userId The uid of the signed-in user.
 * @param dataRepository Gives the events repository.
 * @param timeoutMs How long the load may last, and each step of a save: the read that checks the
 *   role, the write, and after a failure the read that checks whether it was stored. Past it, the
 *   operation is reported as failed. In milliseconds.
 */
class EventLocationViewModel(
    private val eventId: String,
    private val userId: String,
    dataRepository: DataRepository,
    timeoutMs: Long = LOCATION_TIMEOUT_MS,
) : LocationViewModel(timeoutMs) {
  private val eventsRepository = dataRepository.eventsRepository

  override val subject = "event $eventId"

  /** The map starts on EPFL, or null when the user cannot edit the event. */
  override suspend fun loadCameraCenter(): GeoPosition? = EPFL_LOCATION.takeIf {
    canEdit(eventsRepository.getEvent(eventId))
  }

  /**
   * Stores [location] as the location of the event. Only the location of the latest stored event
   * changes. A user who can no longer edit the event writes nothing and [LocationUiState.canEdit]
   * becomes false. A failed or timed-out save is read back to determine whether it succeeded.
   */
  override suspend fun saveLocation(location: Location) {
    try {
      val event = withTimeout(timeoutMs.milliseconds) { eventsRepository.getEvent(eventId) }
      if (!canEdit(event)) {
        Log.w(LOG_TAG, "The current user can no longer edit event $eventId")
        _uiState.update { it.copy(isSaving = false, canEdit = false) }
        return
      }
      withTimeout(timeoutMs.milliseconds) {
        eventsRepository.editEvent(eventId, event.copy(location = location))
      }
      showSaved()
    } catch (e: TimeoutCancellationException) {
      onSaveFailed(location, e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      onSaveFailed(location, e)
    }
  }

  private suspend fun onSaveFailed(location: Location, error: Exception) {
    val storedEvent =
        checkStoredEventOnSaveFailed(eventId, eventsRepository, timeoutMs, LOG_TAG, error)
    if (storedEvent?.location == location) {
      showSaved()
    } else {
      _uiState.update { it.copy(isSaving = false, errorMsg = R.string.event_location_save_failed) }
    }
  }

  private fun showSaved() = _uiState.update { it.copy(isSaving = false, isSaved = true) }

  // A non-member (kicked out) is checked first, since canAct throws for them.
  private fun canEdit(event: Event): Boolean =
      userId in event.roles && event.canAct(userId, Permission.CAN_EDIT_EVENT)
}
