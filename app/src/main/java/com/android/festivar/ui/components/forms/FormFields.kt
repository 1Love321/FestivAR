// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
package com.android.festivar.ui.components.forms

// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.festivar.R
import com.android.festivar.ui.theme.AppTheme

private val FieldShape = RoundedCornerShape(12.dp)

/** The start inset of an error line, lined up with the field's own text. */
private val FieldErrorStartPadding = 16.dp

/** The gap between a field and its error line. */
private val FieldErrorTopPadding = 4.dp

/** Default maximum number of characters of a [FestivarTextField], enough for a title or a name. */
const val DEFAULT_MAX_LENGTH = 80

/** Maximum number of characters of a long, multi-line [FestivarTextField], e.g. a description. */
const val LONG_TEXT_MAX_LENGTH = 500

/**
 * Maximum number of characters of an email or password [FestivarTextField]. An email address can be
 * up to 320 characters (RFC 5321), and a password manager may generate long passwords.
 */
const val CREDENTIAL_MAX_LENGTH = 320

/** Test tags of [FestivarTextField]. */
object FestivarTextFieldTestTags {
  /** The "length/maxLength" counter under the field, shown when `showCounter` is true. */
  const val COUNTER = "festivarTextFieldCounter"
}

/**
 * Fits the edit of a text field in a number of characters by cutting only what was typed or pasted,
 * so the text before and after the cursor is never lost.
 *
 * The typed or pasted part is what lies between the start and the end that [new] shares with [old].
 * For example, with a limit of 5, typing "X" in the middle of "abcde" keeps "abcde", and pasting
 * "0123456789" over the whole of "abc" gives "01234".
 *
 * @param old The text before the edit. One already longer than [maxLength] (saved before the limit)
 *   is kept, but cannot grow.
 * @param new The text after the edit.
 * @param maxLength The most characters the text can have.
 * @return The [new] text, without the end of the typed or pasted part when it does not fit.
 */
internal fun limitEdit(old: String, new: String, maxLength: Int): String {
  val limit = maxOf(maxLength, old.length)
  if (new.length <= limit) return new
  val start = new.commonPrefixWith(old).length
  val end = minOf(new.commonSuffixWith(old).length, old.length - start)
  val typed = new.substring(start, new.length - end)
  val room = limit - start - end
  // An emoji or other character outside the BMP takes two chars: never keep only its first half.
  val cut = if (room > 0 && typed[room - 1].isHighSurrogate()) room - 1 else room
  return new.take(start) + typed.take(cut) + new.takeLast(end)
}

/**
 * Outlined text field in the FestivAR style, with its label sitting on the border. Colors and text
 * style come from the app theme.
 *
 * @param value The text of the field.
 * @param onValueChange Called with the new text, already cut to [maxLength].
 * @param label The label sitting on the border.
 * @param modifier Applied to the field, e.g. to give it a test tag.
 * @param enabled Whether the field can be edited. A disabled one is greyed out and takes no input.
 * @param singleLine Whether the text stays on one line; false for a long text such as a
 *   description.
 * @param isError Whether to draw the field as invalid. Show the message under it with
 *   [FestivarFieldError].
 * @param keyboardOptions The keyboard to show, e.g. `KeyboardOptions(keyboardType =
 *   KeyboardType.Email)`.
 * @param keyboardActions What the action key of the keyboard does.
 * @param visualTransformation How the text is displayed, e.g. [PasswordVisualTransformation] to
 *   hide it.
 * @param trailingIcon Content at the end of the field, e.g. a show/hide password button.
 * @param maxLength Maximum number of characters. Text typed or pasted past it is cut off, see
 *   [limitEdit]. A longer text the field already holds is kept, and the field shows as invalid.
 * @param showCounter Whether to show a "length/maxLength" counter under the field.
 */
@Composable
fun FestivarTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    maxLength: Int = DEFAULT_MAX_LENGTH,
    showCounter: Boolean = false,
) {
  OutlinedTextField(
      value = value,
      onValueChange = { onValueChange(limitEdit(value, it, maxLength)) },
      modifier = modifier.fillMaxWidth(),
      enabled = enabled,
      label = { Text(label) },
      textStyle = MaterialTheme.typography.bodyLarge,
      singleLine = singleLine,
      isError = isError || value.length > maxLength,
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      trailingIcon = trailingIcon,
      supportingText =
          if (showCounter) {
            {
              Text(
                  text = "${value.length}/$maxLength",
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.testTag(FestivarTextFieldTestTags.COUNTER),
              )
            }
          } else null,
      shape = FieldShape,
  )
}

/**
 * Field that looks like [FestivarTextField] but is not typed into: tapping it opens a picker.
 *
 * @param value The picked value, already formatted; empty while nothing is picked.
 * @param label The label sitting on the border.
 * @param onClick Called when the field is tapped, to open the picker.
 * @param modifier Applied to the field, e.g. to give it a test tag.
 * @param enabled Whether the field reacts to taps; it is greyed out otherwise.
 * @param isError Whether to draw the field as invalid.
 */
@Composable
fun FestivarPickerField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
) {
  val currentOnClick by rememberUpdatedState(onClick)
  val interactionSource = remember { MutableInteractionSource() }
  // A read-only text field has no click callback, but it still reports the press on its source.
  LaunchedEffect(interactionSource) {
    interactionSource.interactions.collect { interaction ->
      if (interaction is PressInteraction.Release) currentOnClick()
    }
  }

  OutlinedTextField(
      value = value,
      onValueChange = {},
      modifier = modifier.fillMaxWidth(),
      readOnly = true,
      enabled = enabled,
      label = { Text(label) },
      textStyle = MaterialTheme.typography.bodyLarge,
      singleLine = true,
      isError = isError,
      shape = FieldShape,
      interactionSource = interactionSource,
  )
}

/**
 * Supporting line shown under a field that has an error, as in the Figma "Supporting text": Body
 * small in the theme error color, inset like the field's own text.
 *
 * @param message The text of the error.
 * @param modifier Applied to the line, e.g. to give it a test tag.
 */
@Composable
fun FestivarFieldError(message: String, modifier: Modifier = Modifier) {
  Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.error,
      modifier =
          modifier
              .fillMaxWidth()
              .padding(start = FieldErrorStartPadding, top = FieldErrorTopPadding),
  )
}

/** What is wrong with a field of a form, shown as a message under that field. */
enum class FieldError {
  /** The title was edited and is now blank. */
  EMPTY_TITLE,

  /** The event name was edited and is now blank. */
  EMPTY_EVENT_NAME,

  /** The announcement title was edited and is now blank. */
  EMPTY_ANNOUNCEMENT_TITLE,

  /** The announcement content was edited and is now blank. */
  EMPTY_ANNOUNCEMENT_CONTENT,

  /** The chat name was edited and is now blank. */
  EMPTY_CHAT_NAME,

  /** The chat name is longer than its limit. */
  TOO_LONG_CHAT_NAME,

  /** The end is before the start, or at the same time. */
  END_BEFORE_START,

  /** The estimated time is not a whole number of minutes, or is below 1. */
  INVALID_ESTIMATED_TIME,

  /** The estimated time is above the longest one a task can have. */
  TOO_LONG_ESTIMATED_TIME,

  /** The end is in the past. */
  OUTDATED,

  /** Fewer people than are already assigned. */
  TOO_FEW_SLOTS,

  /** A number of people below the fewest or above the most a task can need. */
  PEOPLE_OUT_OF_RANGE,
}

/**
 * Gives the message shown under a field that has an error.
 *
 * @param error What is wrong with the field.
 * @return The string resource of the message.
 */
@StringRes
fun fieldErrorMessageRes(error: FieldError): Int =
    when (error) {
      FieldError.EMPTY_TITLE -> R.string.field_error_empty_title
      FieldError.EMPTY_EVENT_NAME -> R.string.field_error_empty_event_name
      FieldError.EMPTY_ANNOUNCEMENT_TITLE -> R.string.field_error_empty_announcement_title
      FieldError.EMPTY_ANNOUNCEMENT_CONTENT -> R.string.field_error_empty_announcement_content

      FieldError.EMPTY_CHAT_NAME -> R.string.field_error_empty_chat_name
      FieldError.TOO_LONG_CHAT_NAME -> R.string.field_error_too_long_chat_name
      FieldError.END_BEFORE_START -> R.string.field_error_end_before_start
      FieldError.INVALID_ESTIMATED_TIME -> R.string.field_error_invalid_estimated_time
      FieldError.TOO_LONG_ESTIMATED_TIME -> R.string.field_error_too_long_estimated_time
      FieldError.OUTDATED -> R.string.field_error_outdated
      FieldError.TOO_FEW_SLOTS -> R.string.field_error_too_few_slots
      FieldError.PEOPLE_OUT_OF_RANGE -> R.string.field_error_people_out_of_range
    }

/**
 * Shows a field with the message of its error under it, when there is one.
 *
 * @param error What is wrong with the field; null shows no message.
 * @param errorTag The test tag of the error message.
 * @param modifier Applied to the field and its message together.
 * @param field The field. It draws itself as invalid: only the message is added here.
 */
@Composable
fun FestivarFieldWithError(
    error: FieldError?,
    errorTag: String,
    modifier: Modifier = Modifier,
    field: @Composable () -> Unit,
) {
  Column(modifier = modifier) {
    field()
    error?.let {
      FestivarFieldError(
          message = stringResource(fieldErrorMessageRes(it)),
          modifier = Modifier.testTag(errorTag),
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
internal fun FormFieldsPreview() {
  AppTheme {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
      FestivarTextField(value = "", onValueChange = {}, label = "Title")
      FestivarTextField(value = "Run power to stage", onValueChange = {}, label = "Title")
      FestivarTextField(
          value = "secret",
          onValueChange = {},
          label = "Password",
          visualTransformation = PasswordVisualTransformation(),
      )
      FestivarTextField(
          value = "Bring the cables from the storage room to the main stage.",
          onValueChange = {},
          label = "Description",
          singleLine = false,
          maxLength = LONG_TEXT_MAX_LENGTH,
          showCounter = true,
      )
      Column {
        FestivarTextField(value = "", onValueChange = {}, label = "Title", isError = true)
        FestivarFieldError(message = "Title cannot be empty")
      }
      FestivarPickerField(value = "Sat 17 Oct", label = "Start date", onClick = {})
    }
  }
}
