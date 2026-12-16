package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Job;
import hudson.model.Run;
import hudson.views.ListViewColumn;
import hudson.views.ListViewColumnDescriptor;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;

/**
 * A list view column with a small picture of Chuck's mood for each job's last completed build. Hovering it shows that
 * build's fact. Added under Edit View &gt; Add column.
 */
public class ChuckNorrisColumn extends ListViewColumn {

    /** Creates the column. It has no options. */
    @DataBoundConstructor
    public ChuckNorrisColumn() {}

    /**
     * Gets Chuck's verdict on the job's last completed build.
     * @param job the job shown in the row
     * @return the build's action, or null when no completed build has a fact
     */
    @CheckForNull
    public RoundhouseAction getAction(Job<?, ?> job) {
        Run<?, ?> build = job.getLastCompletedBuild();
        return build == null ? null : build.getAction(RoundhouseAction.class);
    }

    /** Lists the column under Edit View &gt; Add column. */
    @Extension
    @Symbol("chuckNorris")
    public static class DescriptorImpl extends ListViewColumnDescriptor {

        @NonNull
        @Override
        public String getDisplayName() {
            return Messages.ChuckNorrisColumn_DisplayName();
        }

        /**
         * Keeps the column out of new views until someone adds it.
         * @return false
         */
        @Override
        public boolean shownByDefault() {
            return false;
        }
    }
}
