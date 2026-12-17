// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.announcement.details

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.festivar.R
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.EventsRepository
import com.android.festivar.model.event.announcement.Announcement
import com.android.festivar.model.event.canDeleteAnnouncement
import com.android.festivar.model.event.canEditAnnouncement
import com.android.festivar.model.event.role.Permission
import com.android.festivar.model.user.UsersRepository
import java.time.ZonedDateTime
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val LOG_TAG = "AnnouncementDetailsVM"

/**
 * What the signed-in user can do on the announcement shown, as decided by their role in the event.
 *
 * @property canSeeAnnouncement True if the user may see the announcement. It is true until the
 *   event is loaded, and false for a user who is not a member of the event.
 * @property canPin True if the user may pin or unpin the announcement, which counts as editing it.
 * @property canEditAnnouncement True if the user may edit the announcement.
 * @property canDeleteAnnouncement True if the user may delete the announcement.
 */
data class AnnouncementDetailsPermissions(
    val canSeeAnnouncement: Boolean = true,
    val canPin: Boolean = false,
    val canEditAnnouncement: Boolean = false,
    val canDeleteAnnouncement: Boolean = false,
)

/**
 * Computes what the member [uid] can do on [announcement] in this [Event]. A user who is not a
 * member of the event cannot see the announcement, nor do anything on it.
 */
private fun Event.permissionsOf(
    uid: String,
    announcement: Announcement,
): AnnouncementDetailsPermissions =
    if (uid !in roles) AnnouncementDetailsPermissions(canSeeAnnouncement = false)
    else
        AnnouncementDetailsPermissions(
            canSeeAnnouncement = canAct(uid, Permission.CAN_SEE_ANNOUNCEMENT),
            canPin = canEditAnnouncement(uid, announcement),
            canEditAnnouncement = canEditAnnouncement(uid, announcement),
            canDeleteAnnouncement = canDeleteAnnouncement(uid, announcement),
        )

/**
 * UI state of the Announcement Details screen.
 *
 * @property announcement The announcement shown, or null until it is loaded and when the user may
 *   not see it.
 * @property authorName The author's name and surname, or null until loaded and when the account no
 *   longer exists.
 * @property authorNameRes The string resource shown in place of the name of an author whose account
 *   no longer exists, or null.
 * @property eventEndTime The end time of the event that contains the announcement, or null until
 *   loaded.
 * @property isLoading True while the announcement is being loaded.
 * @property isUpdating True while the pin state is being saved.
 * @property permissions What the signed-in user can do on the announcement, updated by each
 *   successful load and by a refused pin change.
 * @property errorMsg The string resource of the latest failure to save the pin state, or null.
 * @property hasLoadError True when the latest load failed. It stays until a load succeeds, and the
 *   [announcement] already loaded is kept.
 */
data class AnnouncementDetailsUiState(
    val announcement: Announcement? = null,
    val authorName: String? = null,
    @param:StringRes val authorNameRes: Int? = null,
    val eventEndTime: ZonedDateTime? = null,
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val permissions: AnnouncementDetailsPermissions = AnnouncementDetailsPermissions(),
    @param:StringRes val errorMsg: Int? = null,
    val hasLoadError: Boolean = false,
) {
  /** Whether the pin button can be used: the user may pin and nothing is loading or saving. */
  val canTogglePin: Boolean
    get() = announcement != null && permissions.canPin && !isLoading && !isUpdating
}

/**
 * Loads an announcement and its author, and saves changes to its pin state.
 *
 * Loading starts when the screen calls [load], such as on each resume or when the user reloads.
 *
 * @param eventId Identifier of the event containing the announcement. It cannot be blank.
 * @param announcementId Identifier of the announcement to show. It cannot be blank.
 * @param userId The uid of the signed-in user, to tell what they can do on the announcement. The
 *   signed-in gate closes the screen on sign-out, so it stays the same for the life of the view
 *   model.
 * @param dataRepository Provides the event and user repositories used by this ViewModel.
 */
class AnnouncementDetailsViewModel(
    private val eventId: String,
    private val announcementId: String,
    private val userId: String,
    private val dataRepository: DataRepository,
) : ViewModel() {
  private val eventsRepository: EventsRepository = dataRepository.eventsRepository
  private val usersRepository: UsersRepository = dataRepository.usersRepository

  init {
    require(eventId.isNotBlank()) { "eventId must not be blank" }
    require(announcementId.isNotBlank()) { "announcementId must not be blank" }
  }

  private val _uiState = MutableStateFlow(AnnouncementDetailsUiState())
  val uiState: StateFlow<AnnouncementDetailsUiState> = _uiState.asStateFlow()

  private var loadJob: Job? = null

  /**
   * Loads the event, announcement, author, and what the user can do on the announcement. An
   * announcement the user may not see is not kept. A failed reload keeps the last loaded details
   * and sets [AnnouncementDetailsUiState.hasLoadError]. Does nothing while a load or a save of the
   * pin state runs.
   */
  fun load() {
    if (_uiState.value.isUpdating || loadJob?.isActive == true) return
    loadJob = viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true) }
      try {
        val event = eventsRepository.getEvent(eventId)
        val announcement =
            event.announcements.firstOrNull { it.announcementId == announcementId }
                ?: throw NoSuchElementException(
                    "Announcement $announcementId not found in event $eventId"
                )
        val authorName =
            try {
              val author = usersRepository.getUser(announcement.authorId)
              listOf(author.name, author.surname).filter(String::isNotBlank).joinToString(" ")
            } catch (_: NoSuchElementException) {
              null
            }
        val permissions = event.permissionsOf(userId, announcement)
        _uiState.update {
          it.copy(
              announcement = announcement.takeIf { permissions.canSeeAnnouncement },
              authorName = authorName,
              authorNameRes =
                  if (authorName == null) R.string.announcement_details_user_fetch_failed else null,
              eventEndTime = event.endDate,
              isLoading = false,
              permissions = permissions,
              hasLoadError = false,
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Error loading announcement $announcementId from event $eventId", e)
        _uiState.update { it.copy(isLoading = false, hasLoadError = true) }
      }
    }
  }

  /**
   * Toggles whether this announcement is pinned. Does nothing while loading or saving, or if the
   * user may not pin. The event is read again before saving: if the user may no longer pin, or if
   * the stored announcement is not the one shown anymore, nothing is saved, and the state gets the
   * save error with the latest announcement and [AnnouncementDetailsUiState.permissions].
   */
  fun togglePin() {
    val before = _uiState.getAndUpdate {
      if (it.canTogglePin) it.copy(isUpdating = true, errorMsg = null) else it
    }
    val announcement = before.announcement?.takeIf { before.canTogglePin } ?: return
    val pinned = !announcement.pinned

    viewModelScope.launch {
      try {
        // The role may have changed since the last load, so it is checked again before saving.
        val event = eventsRepository.getEvent(eventId)
        val current =
            event.announcementOrNull(announcementId)
                ?: throw NoSuchElementException(
                    "Announcement $announcementId not found in event $eventId"
                )
        val permissions = event.permissionsOf(userId, current)
        if (!permissions.canPin || current != announcement) {
          // Nothing is saved: the user sees the latest announcement and permissions first.
          _uiState.update {
            it.copy(
                announcement = current.takeIf { permissions.canSeeAnnouncement },
                isUpdating = false,
                permissions = permissions,
                errorMsg = R.string.announcement_details_save_failed,
            )
          }
          return@launch
        }
        val updated = eventsRepository.setAnnouncementPinned(eventId, announcementId, pinned)
        _uiState.update { it.copy(announcement = updated, isUpdating = false) }
      } catch (e: CancellationException) {
        _uiState.update { it.copy(isUpdating = false) }
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Error updating pin for announcement $announcementId", e)
        _uiState.update {
          it.copy(isUpdating = false, errorMsg = R.string.announcement_details_save_failed)
        }
      }
    }
  }
}
