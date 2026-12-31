// SPDX-License-Identifier: Apache-2.0
package tonegenerator;

/**
 * Self-check for RunPadding and RunDrain, run by tools/test_run_padding.py:
 * compiles this harness with the two classes and runs it. Throws
 * AssertionError on the first failed expectation.
 */
public final class RunPaddingCheck {
    private RunPaddingCheck() { }

    private static void expect(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        // Padding decision at 44100 Hz (minimum = 44100 samples = 1 s).
        expect(RunPadding.padSamples(8820L, 44100, true) == 35280L,
                "200 ms pattern pads to the 1 s minimum");
        expect(8820L + RunPadding.padSamples(8820L, 44100, true) == 44100L,
                "padded total reaches the minimum exactly");
        expect(RunPadding.padSamples(88200L, 44100, true) == 0L,
                "2 s pattern gets no padding");
        expect(RunPadding.padSamples(44100L, 44100, true) == 0L,
                "pattern exactly at the minimum gets no padding");
        expect(RunPadding.padSamples(8820L, 44100, false) == 0L,
                "looping run gets no padding");
        expect(RunPadding.padSamples(0L, 44100, true) == 44100L,
                "empty run pads to the full minimum");

        // Split watermarks: 200 ms of content + padding to 1 s.
        RunDrain drain = new RunDrain(8820L, 35280L);
        expect(drain.totalSamples() == 44100L, "drain total includes padding");
        expect(!drain.onHead(8819L), "no audible end before the real samples");
        expect(drain.onHead(8820L), "audible end fires at the real-sample end");
        expect(!drain.onHead(9000L), "audible end fires only once");
        expect(!drain.drained(44099L), "not drained before the padded total");
        expect(drain.drained(44100L), "drained at the padded total");
        expect(!drain.finish(), "finish after the audible end is a no-op (idempotent)");

        // Backstop: a run whose head never reaches the real samples
        // still reports its audible end exactly once, via finish().
        RunDrain stalled = new RunDrain(8820L, 35280L);
        expect(stalled.finish(), "finish reports the audible end when the head never moved");
        expect(!stalled.finish(), "finish is idempotent");
        expect(!stalled.onHead(8820L), "no second audible end after finish");

        System.out.println("RunPaddingCheck OK");
    }
}
