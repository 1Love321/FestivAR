// Written with the help of an AI coding assistant and reviewed line by line by the author.
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.tasks

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.festivar.R

/** The side padding of the search field and of the zones under it (filters, chips). */
val TaskListHorizontalPadding = 20.dp

/** The padding above and below the search field and the filters. */
val TaskListVerticalPadding = 4.dp

/**
 * Search field shared by the task lists (My tasks and Task overview).
 *
 * @param query the text currently typed.
 * @param onQueryChange called with the new text on each change.
 * @param testTag the test tag of the field, owned by the calling screen.
 */
@Composable
fun TaskSearchField(query: String, onQueryChange: (String) -> Unit, testTag: String) {
  OutlinedTextField(
      value = query,
      onValueChange = onQueryChange,
      placeholder = { Text(stringResource(R.string.tasks_search_hint)) },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      modifier =
          Modifier.fillMaxWidth()
              .padding(horizontal = TaskListHorizontalPadding, vertical = TaskListVerticalPadding)
              .testTag(testTag),
  )
}
