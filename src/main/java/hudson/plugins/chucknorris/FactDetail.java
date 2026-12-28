package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.List;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;

/**
 * Shows a build's fact in the details bar at the top of newer views, such as Pipeline Graph View, which do not render
 * {@code summary.jelly}.
 */
public class FactDetail extends Detail {

    private final RoundhouseAction action;

    FactDetail(Run<?, ?> run, RoundhouseAction action) {
        super(run);
        this.action = action;
    }

    /** Used by {@code detail.jelly}. */
    public RoundhouseAction getAction() {
        return action;
    }

    @Extension
    @SuppressWarnings("rawtypes")
    public static final class Factory extends DetailFactory<Run> {

        @Override
        public Class<Run> type() {
            return Run.class;
        }

        @NonNull
        @Override
        public List<? extends Detail> createFor(@NonNull Run run) {
            RoundhouseAction action = run.getAction(RoundhouseAction.class);
            return action == null ? List.of() : List.of(new FactDetail(run, action));
        }
    }
}
