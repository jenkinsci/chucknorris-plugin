package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import hudson.model.Result;
import hudson.model.Run;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Chuck's streak messages, worked out from chains of build results.
 */
class StreakTest {

    private static final Result S = Result.SUCCESS;
    private static final Result F = Result.FAILURE;
    private static final Result U = Result.UNSTABLE;
    private static final Result A = Result.ABORTED;

    @Test
    void greenStreakStartsAtThreeBuilds() {
        assertNull(Streak.describe(builds(S), Locale.ENGLISH));
        assertNull(Streak.describe(builds(S, S), Locale.ENGLISH));
        assertEquals(green(3), Streak.describe(builds(S, S, S), Locale.ENGLISH));
        assertEquals(green(10), Streak.describe(builds(F, F, nTimes(S, 10)), Locale.ENGLISH));
    }

    @Test
    void failureStreakStartsAtThreeBuilds() {
        assertNull(Streak.describe(builds(F), Locale.ENGLISH));
        assertNull(Streak.describe(builds(F, F), Locale.ENGLISH));
        assertEquals(failures(3), Streak.describe(builds(F, F, F), Locale.ENGLISH));
        assertEquals(failures(5), Streak.describe(builds(S, S, S, F, F, F, F, F), Locale.ENGLISH));
    }

    @Test
    void backToGreenAfterAtLeastTwoFailures() {
        assertNull(Streak.describe(builds(F, S), Locale.ENGLISH), "one failure is not worth a comment");
        assertEquals(backToGreen(2), Streak.describe(builds(F, F, S), Locale.ENGLISH));
        assertEquals(backToGreen(4), Streak.describe(builds(S, F, F, F, F, S), Locale.ENGLISH));
        assertEquals(
                green(3), Streak.describe(builds(F, F, S, S, S), Locale.ENGLISH), "the green streak takes over again");
    }

    @Test
    void unstableAndAbortedBuildsBreakEveryStreak() {
        assertNull(Streak.describe(builds(S, S, U), Locale.ENGLISH));
        assertNull(Streak.describe(builds(F, F, A), Locale.ENGLISH));
        assertNull(Streak.describe(builds(S, S, U, S), Locale.ENGLISH), "an unstable build ends the green streak");
        assertNull(Streak.describe(builds(F, F, A, F), Locale.ENGLISH), "an aborted build ends the failure streak");
        assertNull(
                Streak.describe(builds(F, F, U, S), Locale.ENGLISH),
                "an unstable build in between is not back to green");
    }

    @Test
    void runningBuildHasNoStreak() {
        Run<?, ?> running = builds(S, S, S);
        when(running.isBuilding()).thenReturn(true);
        assertNull(Streak.describe(running, Locale.ENGLISH));

        Run<?, ?> noResult = builds(S, S, S);
        when(noResult.getResult()).thenReturn(null);
        assertNull(Streak.describe(noResult, Locale.ENGLISH));
    }

    /** A job with a long history is not walked to the start: the count stops at the look-back limit. */
    @Test
    void longStreaksStopAtTheLookBackLimit() {
        List<Run<?, ?>> runs = chain(nTimes(S, 500));
        Run<?, ?> latest = runs.get(runs.size() - 1);

        assertEquals(green(Streak.MAX_LOOK_BACK + "+"), Streak.describe(latest, Locale.ENGLISH));

        int lookedAt = 0;
        for (Run<?, ?> run : runs) {
            lookedAt += mockingDetails(run).getInvocations().stream()
                    .filter(i -> i.getMethod().getName().equals("getResult"))
                    .count();
        }
        assertTrue(lookedAt <= Streak.MAX_LOOK_BACK + 1, "looked at " + lookedAt + " build results");

        List<Run<?, ?>> justUnder = chain(nTimes(S, Streak.MAX_LOOK_BACK - 1));
        assertEquals(
                green(Streak.MAX_LOOK_BACK - 1), Streak.describe(justUnder.get(justUnder.size() - 1), Locale.ENGLISH));
    }

    @Test
    void messagesAreTranslated() {
        assertEquals(
                "10 grüne Builds in Folge. Chuck ist zufrieden.",
                Messages._Streak_Green(10).toString(Locale.GERMAN));
        assertEquals(
                "3 échecs d'affilée. Chuck perd patience.",
                Messages._Streak_Failures(3).toString(Locale.FRENCH));
        assertEquals("在 2 次失败后恢复成功。", Messages._Streak_BackToGreen(2).toString(Locale.SIMPLIFIED_CHINESE));
    }

    private static String green(Object count) {
        return Messages._Streak_Green(count).toString(Locale.ENGLISH);
    }

    private static String failures(Object count) {
        return Messages._Streak_Failures(count).toString(Locale.ENGLISH);
    }

    private static String backToGreen(Object count) {
        return Messages._Streak_BackToGreen(count).toString(Locale.ENGLISH);
    }

    private static Result[] nTimes(Result result, int n) {
        return Collections.nCopies(n, result).toArray(new Result[0]);
    }

    /** Builds with the given results, oldest first, and returns the latest. */
    private static Run<?, ?> builds(Object... results) {
        List<Run<?, ?>> runs = chain(Arrays.stream(results)
                .flatMap(r ->
                        r instanceof Result[] array ? Arrays.stream(array) : java.util.stream.Stream.of((Result) r))
                .toArray(Result[]::new));
        return runs.get(runs.size() - 1);
    }

    /** Mocked completed builds with the given results, oldest first, each linked to the one before. */
    private static List<Run<?, ?>> chain(Result... results) {
        Run<?, ?>[] runs = new Run<?, ?>[results.length];
        for (int i = 0; i < results.length; i++) {
            Run<?, ?> run = mock(Run.class);
            when(run.getResult()).thenReturn(results[i]);
            when(run.isBuilding()).thenReturn(false);
            if (i > 0) {
                doReturn(runs[i - 1]).when(run).getPreviousCompletedBuild();
            }
            runs[i] = run;
        }
        return Arrays.asList(runs);
    }
}
