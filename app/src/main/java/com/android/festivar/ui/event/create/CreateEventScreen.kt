package com.android.festivar.ui.event.create

// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>

// Co-authored-by: Copilot App
// Co-authored-by: Claude Fable 5.1 <noreply@anthropic.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.festivar.R
import com.android.festivar.model.map.Location
import com.android.festivar.ui.components.datetime.DateTimeRange
import com.android.festivar.ui.components.forms.FormBackHandling
import com.android.festivar.ui.components.map.LocationSearchState
import com.android.festivar.ui.event.EVENT_IMAGE_MIME_TYPE
import com.android.festivar.ui.event.EventFields
import com.android.festivar.ui.event.EventFormColumn
import com.android.festivar.ui.event.EventFormDeleteImageDialog
import com.android.festivar.ui.event.EventFormImage
import com.android.festivar.ui.event.EventFormLabels
import com.android.festivar.ui.event.EventFormSaveBar
import com.android.festivar.ui.event.EventFormTestTags
import com.android.festivar.ui.event.EventFormTopBar
import com.android.festivar.ui.event.eventDiscard
import com.android.festivar.ui.event.rememberEventImagePicker
import com.android.festivar.ui.theme.AppTheme

/** The test tags of the Create event screen only; those of its form are [EventFormTestTags]. */
object CreateEventScreenTestTags {
  const val SCREEN = "createEventScreen"
}

private val createEventLabels =
    EventFormLabels(
        title = R.string.create_event_title,
        back = R.string.create_event_back,
        submit = R.string.create_event_button,
    )

/**
 * What the user can do on the Create event screen. Lets [CreateEventContent] stay stateless.
 *
 * @property onBack Called when the user goes back.
 * @property onNameChange Called with the new title.
 * @property onRangeChange Called with the new days and times.
 * @property onLocationChange Called with the new text of the location.
 * @property onLocationSelect Called with the suggested place the user taps.
 * @property onLocationFocusLost Called when the location loses the focus.
 * @property onNotesChange Called with the new notes.
 * @property onCreate Called when the user clicks on "Create event".
 * @property onDeleteImageClick Called when the user asks to delete the image.
 */
class CreateEventActions(
    val onBack: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onRangeChange: (DateTimeRange) -> Unit = {},
    val onLocationChange: (String) -> Unit = {},
    val onLocationSelect: (Location) -> Unit = {},
    val onLocationFocusLost: () -> Unit = {},
    val onNotesChange: (String) -> Unit = {},
    val onCreate: () -> Unit = {},
    val onDeleteImageClick: () -> Unit = {},
)

/**
 * The screen that creates an event. It leaves at once when the user cannot create one.
 *
 * @param modifier Applied to the screen.
 * @param viewModel The state and the actions of the form.
 * @param onBack Called when the user leaves without creating the event, or cannot create one.
 * @param onCreated Called once the event is saved, with its id, so the caller can open it.
 * @param launchPhotoPicker Opens the image picker in tests instead of the system one, with the MIME
 *   type to pick, or `null`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    modifier: Modifier = Modifier,
    viewModel: CreateEventViewModel = viewModel(),
    onBack: () -> Unit = {},
    onCreated: (eventId: String) -> Unit = {},
    launchPhotoPicker: ((String) -> Unit)? = null,
) {
  val uiState by viewModel.uiState.collectAsState()
  val locationSuggestions by viewModel.locationSuggestions.collectAsState()
  LaunchedEffect(uiState.createdEventId) { uiState.createdEventId?.let(onCreated) }
  LaunchedEffect(uiState.canCreateEvent) { if (!uiState.canCreateEvent) onBack() }

  val launchPicker = rememberEventImagePicker(viewModel, launchPhotoPicker)

  // A created event also blocks back: the screen is already leaving through onCreated.
  FormBackHandling(
      isSaving = { viewModel.isSavingEvent || uiState.createdEventId != null },
      onBack = {
        viewModel.discardUploadedImage()
        onBack()
      },
      discard =
          eventDiscard(R.string.create_event_discard_title) { viewModel.needsDiscardConfirmation },
  ) { requestBack ->
    CreateEventContent(
        state = uiState,
        locationSuggestions = locationSuggestions,
        actions =
            CreateEventActions(
                onBack = requestBack,
                onNameChange = viewModel::updateName,
                onRangeChange = viewModel::updateRange,
                onLocationChange = viewModel::updateLocation,
                onLocationSelect = viewModel::selectLocation,
                onLocationFocusLost = viewModel::onLocationFocusLost,
                onNotesChange = viewModel::updateNotes,
                onCreate = viewModel::createEvent,
                onDeleteImageClick = viewModel::requestDeleteImage,
            ),
        modifier = modifier,
        launchPicker = launchPicker,
    )
  }

  if (uiState.showDeleteImageConfirmation) {
    EventFormDeleteImageDialog(
        onConfirm = viewModel::confirmDeleteImage,
        onDismiss = viewModel::cancelDeleteImage,
    )
  }
}

/**
 * The stateless Create event screen.
 *
 * @param state The state of the form.
 * @param actions What the user can do.
 * @param modifier Applied to the screen.
 * @param locationSuggestions The places listed under the location.
 * @param launchPicker Opens the image picker for a MIME type.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventContent(
    state: CreateEventUIState,
    actions: CreateEventActions,
    modifier: Modifier = Modifier,
    locationSuggestions: LocationSearchState = LocationSearchState.Idle,
    launchPicker: ((String) -> Unit) = {},
) {
  Scaffold(
      modifier = modifier.testTag(CreateEventScreenTestTags.SCREEN),
      containerColor = MaterialTheme.colorScheme.background,
      topBar = { EventFormTopBar(createEventLabels, actions.onBack) },
      bottomBar = {
        EventFormSaveBar(
            labels = createEventLabels,
            canSubmit = state.canCreate,
            isSaving = state.isSaving,
            errorMsg = state.errorMsg,
            onSubmit = actions.onCreate,
        )
      },
  ) { padding ->
    EventFormColumn(padding) {
      EventFormImage(
          imageUrl = state.imageUrl,
          isSaving = state.isSaving,
          onPickImage = { launchPicker(EVENT_IMAGE_MIME_TYPE) },
          onDeleteImage = actions.onDeleteImageClick,
      )
      EventFields(
          name = state.name,
          nameError = state.nameError,
          range = state.range,
          timesError = state.endDateError,
          location = state.query,
          notes = state.notes,
          allowPast = false,
          enabled = !state.isSaving,
          onNameChange = actions.onNameChange,
          onRangeChange = actions.onRangeChange,
          onLocationChange = actions.onLocationChange,
          onNotesChange = actions.onNotesChange,
          locationSuggestions = locationSuggestions,
          onLocationSelect = actions.onLocationSelect,
          onLocationFocusLost = actions.onLocationFocusLost,
      )
    }
  }
}

@Preview
@Composable
internal fun CreateEventScreenPreview() {
  AppTheme { CreateEventContent(CreateEventUIState(), CreateEventActions()) }
}
