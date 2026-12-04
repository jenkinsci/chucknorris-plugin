package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.model.listeners.RunListener;

/**
 * Gives every completed build a fact when <em>Enable for all jobs</em> is set under Manage Jenkins &gt; Appearance
 * &gt; Chuck Norris. The fact is picked and logged as the post-build action does it. Builds that already got a fact
 * from the post-build action or the {@code chuckNorris} step keep it, with the step's options.
 */
@Extension
public final class AllJobsRunListener extends RunListener<Run<?, ?>> {

    @Override
    public void onCompleted(Run<?, ?> run, @NonNull TaskListener listener) {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.getOrNull();
        if (config == null || !config.isEnableForAllJobs() || run.getAction(RoundhouseAction.class) != null) {
            return;
        }
        new CordellWalkerRecorder().perform(run, listener);
    }
}
