package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import hudson.model.Result;
import hudson.model.Run;
import java.util.Locale;

/**
 * Chuck's comment on a build's streak, shown under the fact: green builds in a row, failures in a row, or back to
 * green after failures. It is worked out from the build and the completed builds before it, looking back at most
 * {@link #MAX_LOOK_BACK} builds so jobs with a long history stay fast.
 */
final class Streak {

    /** The most builds, this one included, that are looked at. A streak that reaches it is shown as "100+". */
    static final int MAX_LOOK_BACK = 100;

    /** The shortest run of green builds, or of failures, that gets a message. */
    static final int MIN_STREAK = 3;

    /** The fewest failures before a green build for "back to green". */
    static final int MIN_FAILURES_BEFORE_GREEN = 2;

    private Streak() {}

    /**
     * Describes the streak that ends with the given build.
     * @param run the build
     * @param locale the language of the message
     * @return the message, or null when the build is still running or is not part of a streak worth a comment
     */
    @CheckForNull
    static String describe(Run<?, ?> run, Locale locale) {
        Result result = run.getResult();
        if (result == null || run.isBuilding()) {
            return null;
        }
        if (Result.SUCCESS.equals(result)) {
            int green = 1 + countBefore(run, Result.SUCCESS, MAX_LOOK_BACK - 1);
            if (green >= MIN_STREAK) {
                return Messages._Streak_Green(count(green)).toString(locale);
            }
            int failures = countBefore(run, Result.FAILURE, MAX_LOOK_BACK - 1);
            if (failures >= MIN_FAILURES_BEFORE_GREEN) {
                return Messages._Streak_BackToGreen(count(failures)).toString(locale);
            }
        } else if (Result.FAILURE.equals(result)) {
            int failures = 1 + countBefore(run, Result.FAILURE, MAX_LOOK_BACK - 1);
            if (failures >= MIN_STREAK) {
                return Messages._Streak_Failures(count(failures)).toString(locale);
            }
        }
        return null;
    }

    /** Counts the completed builds right before {@code run} that ended with {@code result}, up to {@code limit}. */
    private static int countBefore(Run<?, ?> run, Result result, int limit) {
        int count = 0;
        for (Run<?, ?> previous = run.getPreviousCompletedBuild();
                previous != null && count < limit && result.equals(previous.getResult());
                previous = previous.getPreviousCompletedBuild()) {
            count++;
        }
        return count;
    }

    /** The count as shown in the message, with a "+" when the look-back limit was reached. */
    private static String count(int count) {
        return count >= MAX_LOOK_BACK ? MAX_LOOK_BACK + "+" : Integer.toString(count);
    }
}
