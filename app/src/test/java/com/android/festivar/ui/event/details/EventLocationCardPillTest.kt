// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.model.map.geometry.EPFL_LOCATION
import com.android.festivar.ui.components.map.MapCardTestTags
import com.android.festivar.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The task count pill of [EventLocationCard]. */
@RunWith(AndroidJUnit4::class)
class EventLocationCardPillTest {

  @get:Rule val composeTestRule = createComposeRule()

  private var clicks = 0

  private fun setCard(taskCount: Int?) {
    composeTestRule.setContent {
      AppTheme {
        EventLocationCard(
            location = EPFL_LOCATION,
            taskPins = emptyList(),
            taskCount = taskCount,
            onClick = { clicks++ },
        )
      }
    }
  }

  // The pill is merged into the clickable card, so only the unmerged tree has it as a node.
  private fun pill() =
      composeTestRule.onNodeWithTag(
          EventLocationCardTestTags.TASK_COUNT,
          useUnmergedTree = true,
      )

  /** Breaks if the pill does not show the number it is given, in the plural. */
  @Test
  fun thePillShowsTheNumberOfTasks() {
    setCard(taskCount = 12)

    pill().assertIsDisplayed().onChild().assertTextEquals("12 tasks on the map")
  }

  /** Breaks if a single task is counted with the plural form. */
  @Test
  fun thePillUsesTheSingularForOneTask() {
    setCard(taskCount = 1)

    pill().onChild().assertTextEquals("1 task on the map")
  }

  /** Breaks if the pill is hidden when no task is on the map. */
  @Test
  fun thePillIsShownWithZeroTasks() {
    setCard(taskCount = 0)

    pill().assertIsDisplayed().onChild().assertTextEquals("0 tasks on the map")
  }

  /** Breaks if a card given no count still draws the pill. */
  @Test
  fun thereIsNoPillWithoutACount() {
    setCard(taskCount = null)

    pill().assertDoesNotExist()
  }

  /** Breaks if the pill leaves the bottom right quarter of the card. */
  @Test
  fun thePillIsInTheBottomRightCorner() {
    setCard(taskCount = 3)

    val card = composeTestRule.onNodeWithTag(MapCardTestTags.CARD).getBoundsInRoot()
    val pill = pill().getBoundsInRoot()

    assertTrue(pill.left > (card.left + card.right) / 2)
    assertTrue(pill.top > (card.top + card.bottom) / 2)
  }

  /** Breaks if the pill keeps a tap from the card, so tapping it no longer opens the full map. */
  @Test
  fun tappingThePillClicksTheCardOnce() {
    setCard(taskCount = 3)

    pill().performClick()

    assertEquals(1, clicks)
  }

  /** Breaks if the pill is drawn outside the card, so a screen reader reads it on its own. */
  @Test
  fun thePillIsReadWithTheCard() {
    setCard(taskCount = 3)

    composeTestRule.onNodeWithTag(MapCardTestTags.CARD).assertTextContains("3 tasks on the map")
  }
}
