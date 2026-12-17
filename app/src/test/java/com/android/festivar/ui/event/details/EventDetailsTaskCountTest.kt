// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import android.annotation.SuppressLint
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.role.Role
import com.android.festivar.model.map.Location
import com.android.festivar.model.map.geometry.EPFL_LOCATION
import com.android.festivar.model.task.Task
import com.android.festivar.ui.components.map.MapCardTestTags
import com.android.festivar.ui.event.MembersFixture
import com.android.festivar.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** What the Event Details screen gives the task count pill of its map card. */
@RunWith(AndroidJUnit4::class)
class EventDetailsTaskCountTest {

  @get:Rule val composeTestRule = createComposeRule()

  private val place = Location("Stage", EPFL_LOCATION)

  private val event =
      MembersFixture.eventWithRoles(MembersFixture.lea to Role.VISITOR).copy(location = place)

  private fun task(id: String, location: Location?) =
      Task(
          taskId = id,
          eventId = event.eventId,
          title = id,
          location = location,
          ownerId = event.ownerId,
      )

  @SuppressLint("ViewModelConstructorInComposable")
  private fun setContent(event: Event, currentUserId: String = MembersFixture.organizer.uid) {
    composeTestRule.setContent {
      AppTheme {
        EventDetailsScreen(
            viewModel =
                EventDetailsViewModel(
                    MembersFixture.dataRepositoryWith(event),
                    event.eventId,
                    currentUserId,
                ),
            onBack = {},
            onTasksButtonClicked = {},
            onAnnouncementsClicked = {},
            onChatsClicked = {},
            onEditClicked = {},
        )
      }
    }
    composeTestRule.waitForIdle()
  }

  // The pill is merged into the clickable card, so only the unmerged tree has it as a node.
  private fun pill() =
      composeTestRule.onNodeWithTag(
          EventLocationCardTestTags.TASK_COUNT,
          useUnmergedTree = true,
      )

  /** Breaks if a task without a location is counted as on the map. */
  @Test
  fun thePillCountsOnlyTheTasksWithALocation() {
    setContent(event.copy(tasks = listOf(task("a", place), task("b", null), task("c", place))))

    pill().onChild().assertTextEquals("2 tasks on the map")
  }

  /** Breaks if the screen hides the pill when no task is on the map. */
  @Test
  fun thePillShowsZeroWhenNoTaskIsOnTheMap() {
    setContent(event.copy(tasks = listOf(task("a", null))))

    pill().onChild().assertTextEquals("0 tasks on the map")
  }

  /** Breaks if a member who cannot see the tasks is told how many are on the map. */
  @Test
  fun aVisitorSeesTheMapCardWithoutThePill() {
    setContent(event.copy(tasks = listOf(task("a", place))), MembersFixture.lea.uid)

    composeTestRule.onNodeWithTag(MapCardTestTags.CARD).assertExists()
    pill().assertDoesNotExist()
  }
}
