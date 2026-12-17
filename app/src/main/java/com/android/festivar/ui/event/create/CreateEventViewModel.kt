package com.android.festivar.ui.event.create

// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Fable 5.1 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Gemini
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.android.festivar.R
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.event.Event
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.LocationRepository
import com.android.festivar.model.map.LocationRepositoryProvider
import com.android.festivar.model.user.User
import com.android.festivar.ui.components.datetime.DateTimeRange
import com.android.festivar.ui.components.datetime.endAt
import com.android.festivar.ui.components.datetime.endDateError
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

private const val LOG_TAG = "CreateEventViewModel"

/**
 * UI state of the create event form.
 *
 * @property name The title of the event, as typed.
 * @property nameEdited Whether the user changed the title, so that an untouched form shows no error
 *   for it.
 * @property range The days and times of the event, picked in one dates and times component.
 * @property query The text of the location.
 * @property selectedPlace The place to save for [query], or `null` for a text without a position.
 * @property notes The notes, stored as the description of the event.
 * @property isSaving True while the event is being written or its image is being uploaded, so the
 *   button is disabled and a second tap is ignored.
 * @property createdEventId The id of the event once it is saved, or `null` before; the screen then
 *   leaves.
 * @property showDeleteImageConfirmation Whether the delete image confirmation is shown.
 * @property canCreateEvent Whether the user can create an event; the screen leaves when they
 *   cannot.
 * @property zone The time zone of the start and the end of the event.
 * @property errorMsg The string resource of the message shown above the button when the save or the
 *   image failed, or `null` for none.
 * @property imageUrl The URL of the uploaded image, or `null` when there is none.
 */
data class CreateEventUIState(
    val name: String = "",
    val nameEdited: Boolean = false,
    val range: DateTimeRange = DateTimeRange(),
    val query: String = "",
    val selectedPlace: Location? = null,
    val notes: String = "",
    override val isSaving: Boolean = false,
    val createdEventId: String? = null,
    override val showDeleteImageConfirmation: Boolean = false,
    val canCreateEvent: Boolean = true,
    val zone: ZoneId = ZoneId.systemDefault(),
    @StringRes override val errorMsg: Int? = null,
    override val imageUrl: String? = null,
) : EventImageState<CreateEventUIState> {
  override val defersImageDeletion: Boolean
    get() = false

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

  val startDateTime: ZonedDateTime?
    get() = range.startAt(zone)

  val endDateTime: ZonedDateTime?
    get() = range.endAt(zone)

  val nameError: FieldError?
    get() = validateEventName(name, nameEdited)

  /** The error shown under the times, or `null`. See [endDateError]. */
  val endDateError: FieldError?
    get() = endDateError(range, zone)

  val isValid: Boolean
    get() =
        isEventFormValid(
            true,
            name,
            startDateTime,
            endDateTime,
            nameError,
            endDateError,
        )

  /**
   * Whether the "Create event" button can be pressed. It is false while a save is running and once
   * the event is created, so that a tap just after the save cannot create a second event.
   */
  val canCreate: Boolean
    get() = isValid && !isSaving && createdEventId == null

  /**
   * Builds the event of the form, with its creator as its only member.
   *
   * @param eventId The identifier of the new event.
   * @param owner The user who creates the event and owns it.
   * @return The event, with its title and description trimmed.
   * @throws IllegalArgumentException If the form is not valid.
   */
  fun toEvent(eventId: String, owner: User): Event {
    require(isValid) { "The form is not valid." }
    return Event(
        eventId = eventId,
        ownerId = owner.uid,
        title = name.trim(),
        description = notes.trim(),
        members = listOf(owner),
        startDate = startDateTime!!,
        endDate = endDateTime!!,
        location = selectedPlace,
        imageUrl = imageUrl ?: "",
    )
  }
}

private const val TAG = "CreateEventViewModel"
private const val SAVE_TIMEOUT_MS = 15_000L
private const val IMAGE_UPLOAD_TIMEOUT_MS = 60_000L

/**
 * Holds the create event form, validates it and saves the event with the signed-in user as its
 * first member.
 *
 * @param dataRepository The general repository handling the interactions/synchronization/updates
 *   between the different repositories. It coordinates the creation of the event and the update of
 *   its members.
 * @param userId The uid of the signed-in user, blank when nobody is.
 * @param saveTimeoutMs The time a save may take, in milliseconds, before the event is read back to
 *   know whether it was stored.
 * @param imageUploadTimeoutMs The time a picked image may take to upload, in milliseconds, before
 *   the form shows the image error and can be used again.
 * @param ioDispatcher Runs the reads, writes and deletions of the image files.
 * @param isAnonymous Tells whether the signed-in user has an anonymous account, which cannot create
 *   an [Event]. Read when the ViewModel is created and again before saving.
 * @param locationRepository Where the places suggested for the location are searched.
 */
class CreateEventViewModel(
    private val dataRepository: DataRepository,
    private val userId: String = "",
    private val saveTimeoutMs: Long = SAVE_TIMEOUT_MS,
    imageUploadTimeoutMs: Long = IMAGE_UPLOAD_TIMEOUT_MS,
    private val ioDispatcher: CoroutineDispatcher = IO,
    private val isAnonymous: () -> Boolean = { false },
    locationRepository: LocationRepository = LocationRepositoryProvider.repository,
) :
    EventFormViewModel<CreateEventUIState>(
        CreateEventUIState(canCreateEvent = !isAnonymous()),
        locationRepository,
    ) {
  val uiState: StateFlow<CreateEventUIState> = formState

  private var pendingEventId: String? = null
  private var saveJob: Job? = null

  private val imageStorage = dataRepository.imageStorage
  override val imageHandler = EventImageHandler(imageStorage, ioDispatcher, imageUploadTimeoutMs)
  override val imageSaveErrorResId = R.string.create_event_error_image_failed

  override fun clearError(state: CreateEventUIState) = state.copy(errorMsg = null)

  override fun updateNameState(state: CreateEventUIState, newName: String) =
      state.copy(name = newName, nameEdited = true)

  override fun updateRangeState(state: CreateEventUIState, range: DateTimeRange) =
      state.copy(range = range)

  override fun updateLocationState(
      state: CreateEventUIState,
      query: String,
      selectedPlace: Location?,
  ) = state.copy(query = query, selectedPlace = selectedPlace)

  override fun updateNotesState(state: CreateEventUIState, newNotes: String) =
      state.copy(notes = newNotes)

  /**
   * True while the event itself is written. [CreateEventUIState.isSaving] also covers an upload.
   */
  val isSavingEvent: Boolean
    get() = saveJob?.isActive == true

  /** True when leaving would lose something: entered details, or an image still uploading. */
  val needsDiscardConfirmation: Boolean
    get() =
        currentState.createdEventId == null &&
            !isSavingEvent &&
            (hasChanges(currentState) || currentState.isSaving)

  /** Deletes the image uploaded for the form when the user leaves before the event is created. */
  fun discardUploadedImage() {
    val urlToDelete = currentState.imageUrl
    if (currentState.createdEventId == null && !urlToDelete.isNullOrBlank()) {
      viewModelScope.launch(ioDispatcher) {
        try {
          imageStorage.delete(urlToDelete)
        } catch (e: Exception) {
          Log.e(LOG_TAG, "Error deleting image on discard", e)
        }
      }
    }
  }

  /** Deletes the uploaded image when the ViewModel is cleared before the event is created. */
  override fun onCleared() {
    val state = currentState
    val imageUrlToDelete = state.imageUrl
    if (state.createdEventId == null && !imageUrlToDelete.isNullOrBlank()) {
      CoroutineScope(ioDispatcher + NonCancellable).launch {
        try {
          imageStorage.delete(imageUrlToDelete)
        } catch (e: Exception) {
          Log.e(LOG_TAG, "Error deleting image on ViewModel cleared", e)
        }
      }
    }
  }

  private fun hasChanges(state: CreateEventUIState): Boolean =
      state.name.isNotEmpty() ||
          state.range != DateTimeRange() ||
          state.query.isNotEmpty() ||
          state.notes.isNotEmpty() ||
          state.hasImage

  /**
   * Saves the form as a new event with the creator as its first member. Does nothing unless
   * [CreateEventUIState.canCreate]. A failed or timed-out save is read back to determine whether
   * the event was stored; if it was not, the form stays as it is and [CreateEventUIState.errorMsg]
   * is set.
   */
  fun createEvent() {
    if (!currentState.canCreate) return
    val form = currentState
    val eventId = pendingEventId ?: dataRepository.eventsRepository.getNewUid()
    pendingEventId = eventId
    updateState { it.copy(isSaving = true, errorMsg = null) }
    saveJob = viewModelScope.launch {
      try {
        withTimeout(saveTimeoutMs) { save(form, eventId) }
        updateState { it.copy(isSaving = false, createdEventId = eventId) }
      } catch (e: TimeoutCancellationException) {
        onSaveFailed(eventId, e)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onSaveFailed(eventId, e)
      }
    }
  }

  private suspend fun save(form: CreateEventUIState, eventId: String) {
    check(userId.isNotBlank()) { "User not signed in" }
    check(!isAnonymous()) { "An anonymous account user can't create an event." }
    val creator = dataRepository.usersRepository.getUser(userId)

    val newEvent = form.toEvent(eventId, creator)
    dataRepository.createEvent(newEvent)
  }

  private suspend fun onSaveFailed(eventId: String, error: Exception) {
    val storedEvent =
        checkStoredEventOnSaveFailed(
            eventId = eventId,
            eventsRepository = dataRepository.eventsRepository,
            saveTimeoutMs = saveTimeoutMs,
            logTag = TAG,
            error = error,
        )
    val alreadySaved = storedEvent != null

    updateState {
      if (alreadySaved) it.copy(isSaving = false, createdEventId = eventId)
      else it.copy(isSaving = false, errorMsg = R.string.create_event_error_save_failed)
    }
  }
}
