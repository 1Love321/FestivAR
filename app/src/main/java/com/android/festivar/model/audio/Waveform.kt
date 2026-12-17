// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.audio

/** How many bars the waveform of a voice note has, whatever the length of the recording. */
const val WAVEFORM_BAR_COUNT = 40

/**
 * The amplitude that gives a full bar: the loudest one of the 16-bit samples
 * [android.media.MediaRecorder.getMaxAmplitude] reads. A device may still report one more, which
 * [toWaveformBars] counts as this one.
 */
internal const val MAX_AMPLITUDE = Short.MAX_VALUE.toInt()

/**
 * Reduces the amplitudes sampled during a recording to the bars of its waveform. A bar is the
 * loudest sample of its share of the recording, so a short loud sound stays visible. With fewer
 * samples than bars, neighbouring bars repeat a sample. No sample at all, as when the level could
 * never be read, gives no bars, so that it is not mistaken for silence.
 *
 * @param amplitudes The loudest amplitude of each tick of the recording, in order.
 * @return Exactly [WAVEFORM_BAR_COUNT] bars between 0 and 1, or an empty list if [amplitudes] is
 *   empty.
 */
internal fun toWaveformBars(amplitudes: List<Int>): List<Float> {
  if (amplitudes.isEmpty()) return emptyList()

  // The clamp is needed: a device may report 32768, and a bar above 1 would make VoiceNote refuse
  // the note after its audio is uploaded, losing it.
  return amplitudes
      .map { (it.toFloat() / MAX_AMPLITUDE).coerceIn(0f, 1f) }
      .resampledTo(WAVEFORM_BAR_COUNT)
}

/**
 * Shortens or stretches this list: each value is the loudest of its share of the list, so a short
 * loud sound stays visible. With fewer values than [count], neighbours repeat a value. The list
 * must not be empty, unless [count] is 0.
 *
 * @param count How many values to give.
 * @return Exactly [count] values.
 */
internal fun List<Float>.resampledTo(count: Int): List<Float> =
    List(count) { index ->
      val from = index * size / count
      subList(from, maxOf(from + 1, (index + 1) * size / count)).max()
    }
