package hudson.plugins.chucknorris;

import com.cloudbees.hudson.plugins.folder.AbstractFolder;
import hudson.model.Item;
import hudson.model.Run;
import java.util.List;

/** Reads the custom facts of the folders around a build. Needs the cloudbees-folder plugin. */
final class FolderFacts {

    private FolderFacts() {}

    /**
     * Adds the facts of the folders around the run, nearest first.
     * @param run the run
     * @param facts the list to add to
     * @return true if a folder allows only its own facts, so that nothing above it applies
     */
    static boolean collect(Run<?, ?> run, List<String> facts) {
        Object parent = run.getParent().getParent();
        while (parent instanceof Item item) {
            if (item instanceof AbstractFolder<?> folder) {
                ChuckNorrisFolderProperty property = folder.getProperties().get(ChuckNorrisFolderProperty.class);
                if (property != null && !property.getCustomFactList().isEmpty()) {
                    facts.addAll(property.getCustomFactList());
                    if (property.isCustomFactsOnly()) {
                        return true;
                    }
                }
            }
            parent = item.getParent();
        }
        return false;
    }
}
