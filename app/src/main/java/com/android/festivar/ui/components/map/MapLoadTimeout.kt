// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.map

/**
 * How long the load of a full-screen map may last, in milliseconds, before it is reported as
 * failed: the delay of the saves, so that a read which never answers does not keep the spinner up.
 */
internal const val MAP_LOAD_TIMEOUT_MS = 15_000L
