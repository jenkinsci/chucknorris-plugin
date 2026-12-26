package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Action;
import hudson.model.Job;
import hudson.model.Run;
import java.util.Collection;
import java.util.List;
import jenkins.model.TransientActionFactory;

/**
 * Shows the fact and image of a job's last completed build on the project page. {@code LastBuildAction} is not used
 * because Jenkins only looks for it on the last successful build, which a job that has always failed does not have.
 */
@Extension
@SuppressWarnings("rawtypes")
public class RoundhouseActionFactory extends TransientActionFactory<Job> {

    @Override
    public Class<Job> type() {
        return Job.class;
    }

    @Override
    public Class<RoundhouseAction> actionType() {
        return RoundhouseAction.class;
    }

    @NonNull
    @Override
    public Collection<? extends Action> createFor(@NonNull Job job) {
        Run<?, ?> build = job.getLastCompletedBuild();
        return build == null ? List.of() : build.getActions(RoundhouseAction.class);
    }
}
