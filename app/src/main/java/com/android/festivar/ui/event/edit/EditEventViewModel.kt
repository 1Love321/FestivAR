// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.edit

// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Gemini

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.android.festivar.R
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.EventsRepository
import com.android.festivar.model.event.role.Permission
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.LocationRepository
import com.android.festivar.model.map.LocationRepositoryProvider
import com.android.festivar.ui.components.datetime.DateTimeRange
import com.android.festivar.ui.components.datetime.endAt
import com.android.festivar.ui.components.datetime.endDateError as validateEndDateError
import com.android.festivar.ui.components.datetime.startAt
import com.android.festivar.ui.components.forms.FieldError
import com.android.festivar.ui.event.EventFormViewModel
import com.android.festivar.ui.event.EventImageHandler
import com.android.festivar.ui.event.EventImageState
import com.android.festivar.ui.event.checkStoredEventOnSaveFailed
import com.android.festivar.ui.event.isEventFormValid
import com.android.festivar.ui.event.validateEventName
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val SAVE_TIMEOUT_MS = 15_000L
private const val LOG_TAG = "EditEventViewModel"

/** The location text of the form for this event: the name of its location, empty without one. */
private val Event.locationName: String
  get() = location?.name.orEmpty()

/**
 * UI state of the edit event form.
 *
 * @property event The stored event being edited, or `null` before it is loaded.
 * @property name The title of the event, as typed.
 * @property nameEdited Whether the user changed the title, so that an untouched form shows no error
 *   for it.
 * @property range The days and times of the event, picked in one dates and times component.
 * @property query The text of the location.
 * @property selectedPlace The place to save for [query], or `null` for a text without a position.
 * @property notes The notes, stored as the description of the event.
 * @property isLoading Whether the event is being read from the repository.
 * @property isSaving Whether the event is being saved or its image is being uploaded.
 * @property savedEventId The id of the event once it is saved, or `null` before; the screen then
 *   leaves.
 * @property showDeleteImageConfirmation Whether the delete image confirmation is shown.
 * @property canEditEvent `false` when the current user is not a member of the event or their role
 *   cannot edit it, so the screen must leave. `true` until a load or a save finds that.
 * @property errorFetchMsg The string resource of the error shown when the event could not be
 *   loaded, or `null` for none.
 * @property zone The time zone of the start of the event.
 * @property endZone The time zone of the end of the event.
 * @property errorMsg The string resource of the message shown above the button when the save or the
 *   image failed, or `null` for none.
 * @property imageUrl The URL of the image, or `null` when there is none.
 */
data class EditEventUIState(
    val event: Event? = null,
    val name: String = "",
    val nameEdited: Boolean = false,
    val range: DateTimeRange = DateTimeRange(),
    val query: String = "",
    val selectedPlace: Location? = null,
    val notes: String = "",
    val isLoading: Boolean = false,
    override val isSaving: Boolean = false,
    val savedEventId: String? = null,
    override val showDeleteImageConfirmation: Boolean = false,
    val canEditEvent: Boolean = true,
    @param:StringRes val errorFetchMsg: Int? = null,
    val zone: ZoneId = ZoneId.systemDefault(),
    val endZone: ZoneId = ZoneId.systemDefault(),
    @param:StringRes override val errorMsg: Int? = null,
    override val imageUrl: String? = null,
) : EventImageState<EditEventUIState> {
  override val defersImageDeletion: Boolean
    get() = true

  override fun withImageFields(
      imageUrl: String?,
      isSaving: Boolean,
      @StringRes errorMsg: Int?,
      showDeleteImageConfirmation: Boolean,
  ) =
      copy(
          imageUrl = imageUrl,
          isSaving = isSaving,
          errorMsg = errorMsg,
          showDeleteImageConfirmation = showDeleteImageConfirmation,
      )

  /** Start assembled from the selected date, time, and zone, or `null` without a start date. */
  val startDateTime: ZonedDateTime?
    get() = range.startAt(zone)

  /** End assembled from the selected date, time, and zone, or `null` without an end date. */
  val endDateTime: ZonedDateTime?
    get() = range.endAt(endZone)

  /** Validation error for the title field when it has been edited and left blank. */
  val nameError: FieldError?
    get() = validateEventName(name, nameEdited)

  /**
   * The error shown under the times, or `null`. See [validateEndDateError]. The past is allowed on
   * purpose: an event that has ended must still be saveable without changing its dates. The cost is
   * that an upcoming event can also be moved into the past, which is accepted.
   */
  val endDateError: FieldError?
    get() = validateEndDateError(range, zone, endZone = endZone, allowPast = true)

  /** True when the loaded event data is complete and satisfies the form validation rules. */
  val isValid: Boolean
    get() =
        isEventFormValid(
            isLoaded = event != null,
            name = name,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            nameError = nameError,
            endDateError = endDateError,
        )

  /** True when the current draft differs from the original event and therefore needs saving. */
  val hasChanges: Boolean
    get() =
        event != null &&
            (name != event.title ||
                range != event.range() ||
                query.trim() != event.locationName.trim() ||
                selectedPlace != event.location ||
                notes != event.description ||
                (imageUrl ?: "") != event.imageUrl)

  /** True when the form is valid, changed, not busy, and not already saved. */
  val canSave: Boolean
    get() = isValid && hasChanges && !isLoading && !isSaving && savedEventId == null

  /**
   * Builds the edited event while preserving fields not owned by this form.
   *
   * @return [event] with the values of the form.
   * @throws IllegalStateException If no event is loaded.
   * @throws IllegalArgumentException If the form is not valid.
   */
  fun toEvent(): Event {
    val original = checkNotNull(event) { "No event is loaded." }
    require(isValid) { "The form is not valid." }
    return original.copy(
        title = name,
        description = notes,
        startDate = startDateTime!!,
        endDate = endDateTime!!,
        location = selectedPlace,
        imageUrl = imageUrl ?: "",
    )
  }

  /**
   * Loads [event] into the form and resets transient edit state.
   *
   * @param event The stored event to edit.
   * @return The state of the form before any change.
   */
  internal fun load(event: Event): EditEventUIState =
      copy(
          event = event,
          name = event.title,
          nameEdited = false,
          range = event.range(),
          query = event.locationName,
          selectedPlace = event.location,
          notes = event.description,
          isLoading = false,
          isSaving = false,
          savedEventId = null,
          showDeleteImageConfirmation = false,
          errorFetchMsg = null,
          zone = event.startDate.zone,
          endZone = event.endDate.zone,
          errorMsg = null,
          imageUrl = event.imageUrl.ifBlank { null },
      )
}

private fun Event.range() =
    DateTimeRange(
        startDate.toLocalDate(),
        startDate.toLocalTime(),
        endDate.toLocalDate(),
        endDate.toLocalTime(),
    )

/**
 * State and actions of the Edit event screen.
 *
 * @param dataRepository Where the event is read and saved.
 * @param userId The uid of the signed-in user, blank when nobody is.
 * @param saveTimeoutMs The time each step of a save (reading the latest event, then writing it) may
 *   take, in milliseconds, before the event is read back to know whether it was stored. It must be
 *   positive.
 * @param ioDispatcher Runs the reads, writes and deletions of the image files.
 * @param locationRepository Where the places suggested for the location are searched.
 */
class EditEventViewModel(
    private val dataRepository: DataRepository,
    private val userId: String,
    private val saveTimeoutMs: Long = SAVE_TIMEOUT_MS,
    private val ioDispatcher: CoroutineDispatcher = IO,
    locationRepository: LocationRepository = LocationRepositoryProvider.repository,
) : EventFormViewModel<EditEventUIState>(EditEventUIState(), locationRepository) {
  private val eventsRepository: EventsRepository = dataRepository.eventsRepository
  private val imageStorage = dataRepository.imageStorage
  override val imageHandler = EventImageHandler(imageStorage, ioDispatcher)
  override val imageSaveErrorResId = R.string.edit_event_error_save_failed
  val uiState: StateFlow<EditEventUIState> = formState
  private var loadJob: Job? = null

  private var originalImageUrl: String? = null
  private val uploadedImageUrls = mutableSetOf<String>()

  init {
    require(saveTimeoutMs > 0) { "saveTimeoutMs must be positive" }
  }

  override fun updateState(change: (EditEventUIState) -> EditEventUIState) {
    super.updateState { oldState ->
      val newState = change(oldState)
      val newUrl = newState.imageUrl
      if (!newUrl.isNullOrBlank() && newUrl != originalImageUrl) {
        uploadedImageUrls.add(newUrl)
      }
      newState
    }
  }

  override fun clearError(state: EditEventUIState) = state.copy(errorMsg = null)

  override fun updateNameState(state: EditEventUIState, newName: String) =
      state.copy(name = newName, nameEdited = true)

  override fun updateRangeState(state: EditEventUIState, range: DateTimeRange) =
      state.copy(range = range)

  override fun updateLocationState(
      state: EditEventUIState,
      query: String,
      selectedPlace: Location?,
  ) = state.copy(query = query, selectedPlace = selectedPlace)

  override fun updateNotesState(state: EditEventUIState, newNotes: String) =
      state.copy(notes = newNotes)

  /**
   * Makes the place of [event] the stored one of the location search, then loads the event into the
   * form and applies [then] to the loaded state.
   */
  private fun loadStoredEvent(event: Event, then: (EditEventUIState) -> EditEventUIState = { it }) {
    seedLocation(event.location)
    updateState { then(it.load(event)) }
  }

  /**
   * Loads [eventId] and populates the form when the current user can edit the event; otherwise sets
   * [EditEventUIState.canEditEvent] to false without filling the form. A failed load sets
   * [EditEventUIState.errorFetchMsg], as a blank id does if no event is loaded. Does nothing during
   * a load or a save, or once the event is loaded.
   *
   * @param eventId The identifier of the event to edit.
   */
  fun fetchEvent(eventId: String) {
    if (eventId.isBlank()) {
      Log.e(LOG_TAG, "Cannot load an event with a blank id")
      updateState {
        if (it.event == null) {
          it.copy(isLoading = false, errorFetchMsg = R.string.edit_event_error_fetch_failed)
        } else {
          it
        }
      }
      return
    }
    if (currentState.event != null || currentState.isSaving || loadJob?.isActive == true) return

    updateState { it.copy(isLoading = true, errorFetchMsg = null) }
    loadJob = viewModelScope.launch {
      try {
        val event = eventsRepository.getEvent(eventId)
        if (canEdit(event)) {
          originalImageUrl = event.imageUrl.ifBlank { null }
          loadStoredEvent(event)
        } else {
          updateState { it.copy(isLoading = false, canEditEvent = false) }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Loading event $eventId failed", e)
        updateState {
          it.copy(isLoading = false, errorFetchMsg = R.string.edit_event_error_fetch_failed)
        }
      }
    }
  }

  /**
   * Deletes the images uploaded for the form, except the stored one, and restores the loaded event,
   * when the user leaves without saving.
   */
  fun discardChanges() {
    val urlsToDelete = uploadedImageUrls.filter { it != originalImageUrl }
    uploadedImageUrls.clear()
    deleteImagesFromStorage(urlsToDelete, "discard")
    currentState.event?.let { loadStoredEvent(it) }
  }

  /**
   * Saves the form. Does nothing unless [EditEventUIState.canSave]. The latest stored event is read
   * first: if the current user can no longer edit it, nothing is written and
   * [EditEventUIState.canEditEvent] is set to false. A failed or timed-out save is read back to
   * determine whether it succeeded; if it did not, [EditEventUIState.errorMsg] is set.
   */
  fun saveChanges() {
    val state = currentState
    if (!state.canSave) return
    val updatedEvent = state.toEvent()
    updateState { it.copy(isSaving = true, errorMsg = null) }
    viewModelScope.launch {
      try {
        val latestEvent =
            withTimeout(saveTimeoutMs) { eventsRepository.getEvent(updatedEvent.eventId) }

        if (!canEdit(latestEvent)) {
          updateState { it.copy(isSaving = false, canEditEvent = false) }
          return@launch
        }

        val eventToSave =
            latestEvent.copy(
                title = updatedEvent.title,
                description = updatedEvent.description,
                startDate = updatedEvent.startDate,
                endDate = updatedEvent.endDate,
                location = updatedEvent.location,
                imageUrl = updatedEvent.imageUrl,
            )
        withTimeout(saveTimeoutMs) { eventsRepository.editEvent(eventToSave.eventId, eventToSave) }
        val savedImageUrl = eventToSave.imageUrl.ifBlank { null }
        cleanUpSupersededImagesOnSave(savedImageUrl)
        loadStoredEvent(eventToSave) { it.copy(savedEventId = eventToSave.eventId) }
      } catch (e: TimeoutCancellationException) {
        onSaveFailed(updatedEvent, e)
      } catch (e: CancellationException) {
        updateState { it.copy(isSaving = false) }
        throw e
      } catch (e: Exception) {
        onSaveFailed(updatedEvent, e)
      }
    }
  }

  private suspend fun onSaveFailed(updatedEvent: Event, error: Exception) {
    val storedEvent =
        checkStoredEventOnSaveFailed(
            eventId = updatedEvent.eventId,
            eventsRepository = eventsRepository,
            saveTimeoutMs = saveTimeoutMs,
            logTag = LOG_TAG,
            error = error,
        )

    if (storedEvent != null && storedEvent.hasSameFormValuesAs(updatedEvent)) {
      val savedImageUrl = storedEvent.imageUrl.ifBlank { null }
      cleanUpSupersededImagesOnSave(savedImageUrl)
      loadStoredEvent(storedEvent) { it.copy(savedEventId = storedEvent.eventId) }
    } else {
      updateState { it.copy(isSaving = false, errorMsg = R.string.edit_event_error_save_failed) }
    }
  }

  private fun cleanUpSupersededImagesOnSave(savedImageUrl: String?) {
    val urlsToDelete = mutableListOf<String>()
    val original = originalImageUrl
    if (!original.isNullOrBlank() && original != savedImageUrl) {
      urlsToDelete.add(original)
    }
    urlsToDelete.addAll(uploadedImageUrls.filter { it != savedImageUrl })
    uploadedImageUrls.clear()
    originalImageUrl = savedImageUrl
    deleteImagesFromStorage(urlsToDelete, "save")
  }

  private fun deleteImagesFromStorage(urls: List<String>, actionTag: String) {
    if (urls.isEmpty()) return
    CoroutineScope(ioDispatcher + NonCancellable).launch {
      for (url in urls) {
        try {
          imageStorage.delete(url)
        } catch (e: Exception) {
          Log.e(LOG_TAG, "Error deleting image on $actionTag: $url", e)
        }
      }
    }
  }

  override fun onCleared() {
    if (currentState.savedEventId == null) {
      val urlsToDelete = uploadedImageUrls.filter { it != originalImageUrl }
      uploadedImageUrls.clear()
      deleteImagesFromStorage(urlsToDelete, "ViewModel cleared")
    }
  }

  private fun Event.hasSameFormValuesAs(other: Event): Boolean =
      title == other.title &&
          description == other.description &&
          startDate == other.startDate &&
          endDate == other.endDate &&
          location == other.location &&
          imageUrl == other.imageUrl

  /**
   * Tells whether the current user can edit [event]: they must be a member of it and their role
   * must have [Permission.CAN_EDIT_EVENT]. A non-member gets `false` instead of the exception
   * thrown by [Event.canAct].
   *
   * @param event The [Event] the current user wants to edit.
   * @return `true` if the current user is a member of [event] whose role can edit it, `false`
   *   otherwise.
   */
  private fun canEdit(event: Event): Boolean =
      userId in event.roles && event.canAct(userId, Permission.CAN_EDIT_EVENT)
}
