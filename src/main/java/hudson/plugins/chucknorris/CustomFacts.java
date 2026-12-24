package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import hudson.model.Run;
import java.util.ArrayList;
import java.util.List;
import jenkins.model.Jenkins;

/**
 * The custom facts a build picks from: those of its folders, from the nearest one up, then the global ones.
 *
 * @param facts the custom facts
 * @param only true to leave the built-in facts out
 */
record CustomFacts(List<String> facts, boolean only) {

    static CustomFacts of(Run<?, ?> run, @CheckForNull ChuckNorrisConfiguration config) {
        List<String> facts = new ArrayList<>();
        // FolderFacts refers to cloudbees-folder classes, so it must only be loaded when that plugin is installed.
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        if (jenkins != null && jenkins.getPlugin("cloudbees-folder") != null && FolderFacts.collect(run, facts)) {
            return new CustomFacts(List.copyOf(facts), true);
        }
        if (config == null) {
            return new CustomFacts(List.copyOf(facts), false);
        }
        facts.addAll(config.getCustomFactList());
        return new CustomFacts(List.copyOf(facts), config.isCustomFactsOnly());
    }
}
