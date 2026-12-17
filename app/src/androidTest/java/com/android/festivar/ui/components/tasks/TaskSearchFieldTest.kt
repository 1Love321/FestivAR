// Written with the help of an AI coding assistant and reviewed line by line by the author.
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.tasks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskSearchFieldTest {

  @get:Rule val composeTestRule = createComposeRule()

  private companion object {
    const val TAG = "search_field"
  }

  /** Breaks if the field ignores the test tag of its screen or does not show the query. */
  @Test
  fun showsQueryUnderTheGivenTag() {
    composeTestRule.setContent {
      AppTheme { TaskSearchField(query = "stage", onQueryChange = {}, testTag = TAG) }
    }
    composeTestRule.onNodeWithTag(TAG).assertTextContains("stage")
  }

  /** Breaks if typing in the field is not reported through onQueryChange. */
  @Test
  fun reportsEachChange() {
    var query by mutableStateOf("")
    val reported = mutableListOf<String>()
    composeTestRule.setContent {
      AppTheme {
        TaskSearchField(
            query = query,
            onQueryChange = {
              reported.add(it)
              query = it
            },
            testTag = TAG,
        )
      }
    }
    composeTestRule.onNodeWithTag(TAG).performTextInput("bar")
    assertEquals(listOf("bar"), reported)
  }
}
