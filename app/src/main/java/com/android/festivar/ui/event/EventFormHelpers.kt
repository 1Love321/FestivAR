package com.android.festivar.ui.event

// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.EventsRepository
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.LocationRepository
import com.android.festivar.ui.components.datetime.DateTimeRange
import com.android.festivar.ui.components.forms.FieldError
import com.android.festivar.ui.components.map.LocationFormViewModel
import java.io.File
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout

/**
 * The base of the create and edit event ViewModels: the form setters, the image and, from
 * [LocationFormViewModel], the location field.
 *
 * @param initialState The state of the form when it opens.
 * @param locationRepository Where the places suggested for the location are searched.
 */
abstract class EventFormViewModel<S : EventImageState<S>>(
    initialState: S,
    locationRepository: LocationRepository,
) : LocationFormViewModel(locationRepository) {
  private val _uiState = MutableStateFlow(initialState)
  protected val formState: StateFlow<S> = _uiState.asStateFlow()
  protected val currentState: S
    get() = _uiState.value

  protected abstract val imageHandler: EventImageHandler
  @get:StringRes protected abstract val imageSaveErrorResId: Int

  /**
   * Removes the error message of the form.
   *
   * @param state The state to change.
   * @return [state] without its error.
   */
  protected abstract fun clearError(state: S): S

  /**
   * Sets the title of the event.
   *
   * @param state The state to change.
   * @param newName The title, as typed.
   * @return [state] with the title, marked as edited.
   */
  protected abstract fun updateNameState(state: S, newName: String): S

  /**
   * Sets the days and times of the event.
   *
   * @param state The state to change.
   * @param range The days and times.
   * @return [state] with the days and times.
   */
  protected abstract fun updateRangeState(state: S, range: DateTimeRange): S

  /**
   * Sets the location of the event.
   *
   * @param state The state to change.
   * @param query The text of the location.
   * @param selectedPlace The place to save for [query], or `null` for a text without a position.
   * @return [state] with the location.
   */
  protected abstract fun updateLocationState(state: S, query: String, selectedPlace: Location?): S

  /**
   * Sets the notes of the event.
   *
   * @param state The state to change.
   * @param newNotes The notes, as typed.
   * @return [state] with the notes.
   */
  protected abstract fun updateNotesState(state: S, newNotes: String): S

  /**
   * Changes the state of the form, keeping its error message unless [change] removes it.
   *
   * @param change Gives the new state from the current one.
   */
  protected open fun updateState(change: (S) -> S) {
    _uiState.update(change)
  }

  private fun edit(change: (S) -> S) {
    _uiState.update { clearError(change(it)) }
  }

  /**
   * Sets the title of the event and clears the error of the form.
   *
   * @param newName The title, as typed.
   */
  fun updateName(newName: String) = edit { updateNameState(it, newName) }

  /**
   * Sets the days and times of the event and clears the error of the form.
   *
   * @param range The days and times.
   */
  fun updateRange(range: DateTimeRange) = edit { updateRangeState(it, range) }

  /**
   * Sets the notes of the event and clears the error of the form.
   *
   * @param newNotes The notes, as typed.
   */
  fun updateNotes(newNotes: String) = edit { updateNotesState(it, newNotes) }

  override fun setLocation(query: String, selectedPlace: Location?) = edit {
    updateLocationState(it, query, selectedPlace)
  }

  internal fun deleteTemporaryImageForTesting(file: File) = imageHandler.deleteTemporaryImage(file)

  /** Opens the delete image confirmation dialog if an image is present. */
  fun requestDeleteImage() {
    imageHandler.requestDeleteImage(currentState, ::updateState)
  }

  /**
   * Sets the image of the form without any upload, for the tests.
   *
   * @param url The URL of the image, or `null` for none.
   */
  internal fun setImageUrlForTesting(url: String?) {
    updateState { imageHandler.setImageUrl(it, url) }
  }

  /** Closes the delete image confirmation dialog without deleting the image. */
  fun cancelDeleteImage() {
    imageHandler.cancelDeleteImage(::updateState)
  }

  /**
   * Removes the image from the form and closes the confirmation dialog. The file is also deleted
   * from storage, unless the state defers it ([EventImageState.defersImageDeletion]), as on the
   * edit form.
   */
  fun confirmDeleteImage() {
    imageHandler.confirmDeleteImage(currentState, viewModelScope, ::updateState)
  }

  /**
   * Uploads the image the user picked and makes it the image of the form. See
   * [EventImageHandler.updateImage].
   *
   * @param uri Where the picked image is read.
   * @param contentResolver Reads the file behind [uri].
   * @param cacheDir Where the image is copied while it is uploaded.
   */
  fun updateImage(uri: Uri, contentResolver: ContentResolver, cacheDir: File) {
    imageHandler.updateImage(
        uri = uri,
        contentResolver = contentResolver,
        cacheDir = cacheDir,
        currentState = currentState,
        coroutineScope = viewModelScope,
        saveErrorResId = imageSaveErrorResId,
        updateState = ::updateState,
    )
  }
}

/**
 * Checks the title of an event form.
 *
 * @param name The title, as typed.
 * @param edited Whether the user changed the title: an untouched one shows no error.
 * @return [FieldError.EMPTY_EVENT_NAME] for an edited title that is blank, `null` otherwise.
 */
internal fun validateEventName(name: String, edited: Boolean): FieldError? =
    if (edited && name.isBlank()) FieldError.EMPTY_EVENT_NAME else null

/**
 * Tells whether an event form can be saved.
 *
 * @param isLoaded Whether the data the form needs is there.
 * @param name The title, as typed.
 * @param startDateTime When the event starts, or `null` while it is not fully picked.
 * @param endDateTime When the event ends, or `null` while it is not fully picked.
 * @param nameError The error of the title, or `null` for none.
 * @param endDateError The error of the times, or `null` for none.
 * @return `true` if everything needed is filled in without an error, `false` otherwise.
 */
internal fun isEventFormValid(
    isLoaded: Boolean,
    name: String,
    startDateTime: ZonedDateTime?,
    endDateTime: ZonedDateTime?,
    nameError: FieldError?,
    endDateError: FieldError?,
): Boolean =
    isLoaded &&
        name.isNotBlank() &&
        startDateTime != null &&
        endDateTime != null &&
        nameError == null &&
        endDateError == null

/**
 * Reads an event back after its save failed, since the save may have been written all the same. The
 * caller decides whether the stored event is the saved one.
 *
 * @param eventId The identifier of the event.
 * @param eventsRepository Where the event is read.
 * @param saveTimeoutMs The time the read may take, in milliseconds.
 * @param logTag The tag of the logs.
 * @param error Why the save failed, for the logs.
 * @return The stored event, or `null` if it does not exist or could not be read in time.
 */
internal suspend fun checkStoredEventOnSaveFailed(
    eventId: String,
    eventsRepository: EventsRepository,
    saveTimeoutMs: Long,
    logTag: String,
    error: Exception,
): Event? {
  Log.w(logTag, "Saving event failed; checking whether it was stored", error)
  return try {
    withTimeout(saveTimeoutMs) { eventsRepository.getEvent(eventId) }
  } catch (e: TimeoutCancellationException) {
    Log.e(logTag, "Could not verify event save before timeout", e)
    null
  } catch (e: CancellationException) {
    throw e
  } catch (checkError: Exception) {
    Log.e(logTag, "Could not verify event save", checkError)
    null
  }
}
