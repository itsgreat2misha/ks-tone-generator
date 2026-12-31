// SPDX-License-Identifier: Apache-2.0
package tonegenerator;

/**
 * Playback-head bookkeeping for one tone run, split at the end of the
 * audible content.
 *
 * <p>A run writes {@code realSamples} of pattern content plus, for
 * short finite runs, trailing silence padding (see {@link RunPadding}).
 * The run has two watermarks:
 * <ul>
 *   <li><b>Audible end</b> — the playback head passes the real samples.
 *       The pattern is over audibly: the caller publishes Idle, flips
 *       the pattern's switch off and restores the alarm volume at this
 *       point, exactly as if the run had ended.</li>
 *   <li><b>Drained</b> — the head passes everything written, padding
 *       included. Only then is the track stopped and released.</li>
 * </ul>
 * {@link #onHead} reports the audible end exactly once;
 * {@link #finish} is the idempotent backstop for runs whose head never
 * reaches the real samples (a stop, or a stall): it reports the
 * audible end once if {@link #onHead} never did, and never twice, so
 * the caller's teardown (status, switch, volume restore) happens
 * exactly once per run however the run ends.
 */
final class RunDrain {
    private final long realSamples;
    private final long totalSamples;
    private boolean audibleEnded;

    RunDrain(long realSamples, long padSamples) {
        this.realSamples = realSamples;
        this.totalSamples = realSamples + Math.max(0L, padSamples);
    }

    long totalSamples() {
        return totalSamples;
    }

    /** True when the head has consumed everything written, padding included. */
    boolean drained(long headPosition) {
        return headPosition >= totalSamples;
    }

    /**
     * Feeds a playback-head reading. Returns true exactly once, on the
     * first reading at or past the end of the real (audible) samples.
     */
    boolean onHead(long headPosition) {
        if (!audibleEnded && headPosition >= realSamples) {
            audibleEnded = true;
            return true;
        }
        return false;
    }

    /**
     * Backstop at run end: returns true if the audible end has not
     * been reported yet (and marks it reported), false otherwise.
     */
    boolean finish() {
        if (!audibleEnded) {
            audibleEnded = true;
            return true;
        }
        return false;
    }
}
