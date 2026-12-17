// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.actions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lets an action start once, then refuses the next ones until the guard is opened again with
 * [reset]. The screens use it through [rememberActionGuard].
 */
class ActionGuard {
  private val guarded = AtomicBoolean(false)

  /**
   * Runs an action and closes the guard, or does nothing when the guard is already closed.
   *
   * @param action The action to run.
   */
  fun run(action: () -> Unit) {
    if (guarded.compareAndSet(false, true)) action()
  }

  /** Opens the guard again, so that the next [run] works. */
  fun reset() {
    guarded.set(false)
  }
}

/**
 * Guards an async action against repeated taps: the first tap runs it, and the next ones do nothing
 * until it has finished.
 *
 * The guard opens again only when [isRunning] goes back to false. An action that returns without
 * ever making it true leaves the guard closed, so the next taps do nothing.
 *
 * @param isRunning Whether the action is running; it is refused while it is.
 * @param action Starts the action.
 * @return The guarded action, to give to the button.
 */
@Composable
fun rememberActionGuard(isRunning: Boolean, action: () -> Unit): () -> Unit {
  val guard = remember { ActionGuard() }
  LaunchedEffect(isRunning) { if (!isRunning) guard.reset() }
  return remember(isRunning, action) { { if (!isRunning) guard.run(action) } }
}
