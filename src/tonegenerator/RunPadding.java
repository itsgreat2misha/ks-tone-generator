// SPDX-License-Identifier: Apache-2.0
package tonegenerator;

/**
 * Minimum-length padding for finite tone runs.
 *
 * <p>Some devices never start consuming a very short AudioTrack stream:
 * the playback head stays at zero, the run's drain wait runs to its
 * deadline, and stopping the track discards the pattern unheard (a
 * 200 ms pattern reproduced this on a Portal; a 450 ms one played).
 * Padding a finite run with trailing silence up to a safe minimum
 * total of written samples makes the audio path consume the real
 * samples. The padding is silence after the pattern's final sample,
 * so the audible content and its timing are unchanged.
 *
 * <p>Looping runs are never padded: a looped sweep runs until it is
 * stopped, and padding would change neither its sound nor its stop
 * latency.
 */
final class RunPadding {
    /** Finite runs are padded to at least this many milliseconds of written samples. */
    static final long MIN_RUN_MS = 1000L;

    private RunPadding() { }

    /**
     * Samples of silence to append after a run of {@code totalSamples}
     * written samples so the run reaches the minimum total. Zero when
     * the run already meets the minimum, and zero for non-finite
     * (looping) runs.
     */
    static long padSamples(long totalSamples, int sampleRate, boolean finiteRun) {
        if (!finiteRun) return 0L;
        long minimum = (long) sampleRate * MIN_RUN_MS / 1000L;
        return totalSamples < minimum ? minimum - totalSamples : 0L;
    }
}
