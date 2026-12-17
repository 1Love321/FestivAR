// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.festivar.ui.components.forms.DiscardDialogTags
import com.android.festivar.ui.components.forms.FormBarTags
import com.android.festivar.ui.components.forms.FormDiscard
import com.android.festivar.ui.components.forms.FormSaveBar
import com.android.festivar.ui.components.forms.FormTopBar
import com.android.festivar.ui.components.forms.formColumn
import com.android.festivar.ui.components.layout.ScreenSidePadding

/** The space between the edges of the screen and the fields or the button of an event form. */
private val EventFormEdgePadding = ScreenSidePadding

/** The test tags of the event forms, the same on the create and the edit screen. */
object EventFormTestTags {
  const val TITLE = "eventFormTitle"
  const val BACK_BUTTON = "eventFormBackButton"
  const val NAME_FIELD = "eventFormNameField"
  const val NAME_ERROR = "eventFormNameError"
  const val DATES_FIELD = "eventFormDatesField"
  const val START_TIME_FIELD = "eventFormStartTimeField"
  const val END_TIME_FIELD = "eventFormEndTimeField"
  const val END_DATE_ERROR = "eventFormEndDateError"
  const val LOCATION_FIELD = "eventFormLocationField"
  const val LOCATION_RESULT = "eventFormLocationResult"
  const val LOCATION_ATTRIBUTION = "eventFormLocationAttribution"
  const val LOCATION_NO_RESULT = "eventFormLocationNoResult"
  const val LOCATION_ERROR = "eventFormLocationError"
  const val DESCRIPTION_FIELD = "eventFormDescriptionField"
  const val IMAGE_SELECT_BUTTON = "eventFormImageSelectButton"
  const val IMAGE_PREVIEW = "eventFormImagePreview"
  const val IMAGE_LOADING = "eventFormImageLoading"
  const val DELETE_IMAGE_BUTTON = "eventFormDeleteImageButton"
  const val DELETE_IMAGE_CONFIRM_DIALOG = "eventFormDeleteImageConfirmDialog"
  const val DELETE_IMAGE_CONFIRM_BUTTON = "eventFormDeleteImageConfirmButton"
  const val DELETE_IMAGE_DISMISS_BUTTON = "eventFormDeleteImageDismissButton"
  const val SUBMIT_BUTTON = "eventFormSubmitButton"
  const val SAVING_INDICATOR = "eventFormSaving"
  const val SAVE_ERROR = "eventFormSaveError"
  const val DISCARD_DIALOG = "eventFormDiscardDialog"
  const val DISCARD_BUTTON = "eventFormDiscardButton"
  const val KEEP_EDITING_BUTTON = "eventFormKeepEditingButton"
}

/**
 * Describes the discard dialog of the event forms, shown when going back from a form with entered
 * details.
 *
 * @param title The string resource of the question asked.
 * @param needsConfirmation Gives whether leaving would lose something.
 * @return The dialog, with the test tags of the event forms.
 */
internal fun eventDiscard(@StringRes title: Int, needsConfirmation: () -> Boolean) =
    FormDiscard(
        needsConfirmation = needsConfirmation,
        title = title,
        tags =
            DiscardDialogTags(
                dialog = EventFormTestTags.DISCARD_DIALOG,
                discardButton = EventFormTestTags.DISCARD_BUTTON,
                keepEditingButton = EventFormTestTags.KEEP_EDITING_BUTTON,
            ),
    )

/**
 * The texts that differ between the event forms.
 *
 * @property title The string resource of the title in the top bar.
 * @property back The string resource of the description of the back button.
 * @property submit The string resource of the text of the button at the bottom.
 */
data class EventFormLabels(
    @param:StringRes val title: Int,
    @param:StringRes val back: Int,
    @param:StringRes val submit: Int,
)

/** The tags of the bars of the event forms. */
private val eventFormBarTags =
    FormBarTags(
        title = EventFormTestTags.TITLE,
        backButton = EventFormTestTags.BACK_BUTTON,
        submitButton = EventFormTestTags.SUBMIT_BUTTON,
        saveError = EventFormTestTags.SAVE_ERROR,
        savingIndicator = EventFormTestTags.SAVING_INDICATOR,
    )

/**
 * The top bar of the event forms: the back button and the title.
 *
 * @param labels The texts of the form.
 * @param onBack Called when the back button is clicked.
 */
@Composable
internal fun EventFormTopBar(labels: EventFormLabels, onBack: () -> Unit) {
  FormTopBar(labels.title, labels.back, eventFormBarTags, onBack)
}

/**
 * The bottom bar of the event forms: the error line of a failed save or image above the button,
 * which shows a spinner while saving.
 *
 * @param labels The texts of the form, with the one of the button.
 * @param canSubmit Whether the button can be pressed.
 * @param isSaving Whether the form is being saved or its image is being uploaded.
 * @param errorMsg The string resource of the error shown above the button, or `null` for none.
 * @param onSubmit Called when the button is clicked.
 */
@Composable
internal fun EventFormSaveBar(
    labels: EventFormLabels,
    canSubmit: Boolean,
    isSaving: Boolean,
    @StringRes errorMsg: Int?,
    onSubmit: () -> Unit,
) {
  FormSaveBar(
      submit = labels.submit,
      canSubmit = canSubmit,
      errorMsg = errorMsg,
      tags = eventFormBarTags,
      onSubmit = onSubmit,
      isSaving = isSaving,
  )
}

/**
 * The scrolling column that holds the fields of the event forms, below their top bar.
 *
 * @param padding The space the bars of the screen take.
 * @param content The fields of the form.
 */
@Composable
internal fun EventFormColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
  Column(
      modifier = Modifier.formColumn(padding, PaddingValues(horizontal = EventFormEdgePadding)),
      content = content,
  )
}
