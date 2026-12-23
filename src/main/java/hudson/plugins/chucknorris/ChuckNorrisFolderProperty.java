package hudson.plugins.chucknorris;

import com.cloudbees.hudson.plugins.folder.AbstractFolder;
import com.cloudbees.hudson.plugins.folder.AbstractFolderProperty;
import com.cloudbees.hudson.plugins.folder.AbstractFolderPropertyDescriptor;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;

/**
 * Custom facts for the jobs under a folder. They are added to the facts of the parent folders and the global ones,
 * or replace them.
 */
public class ChuckNorrisFolderProperty extends AbstractFolderProperty<AbstractFolder<?>> {

    private List<String> customFactList = new ArrayList<>();

    private boolean customFactsOnly;

    @DataBoundConstructor
    public ChuckNorrisFolderProperty() {}

    /**
     * Gets the custom facts, one per line.
     * @return the custom facts, or null if there are none
     */
    public String getCustomFacts() {
        List<String> facts = getCustomFactList();
        return facts.isEmpty() ? null : String.join("\n", facts);
    }

    /**
     * Sets the custom facts, one per line.
     * @param customFacts the custom facts
     */
    @DataBoundSetter
    public void setCustomFacts(String customFacts) {
        this.customFactList = ChuckNorrisConfiguration.parse(customFacts);
    }

    public boolean isCustomFactsOnly() {
        return customFactsOnly;
    }

    @DataBoundSetter
    public void setCustomFactsOnly(boolean customFactsOnly) {
        this.customFactsOnly = customFactsOnly;
    }

    List<String> getCustomFactList() {
        return customFactList == null ? Collections.emptyList() : Collections.unmodifiableList(customFactList);
    }

    /** Registered only when the cloudbees-folder plugin is installed. */
    @Extension(optional = true)
    @Symbol("chuckNorrisFacts")
    public static class DescriptorImpl extends AbstractFolderPropertyDescriptor {

        @NonNull
        @Override
        public String getDisplayName() {
            return "Chuck Norris";
        }
    }
}
