package hudson.plugins.chucknorris;

import hudson.Extension;
import hudson.ExtensionList;
import hudson.Util;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import jenkins.appearance.AppearanceCategory;
import jenkins.model.GlobalConfiguration;
import jenkins.model.GlobalConfigurationCategory;
import jenkins.model.Jenkins;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundSetter;

/**
 * Controller-wide Chuck Norris settings, on the Manage Jenkins &gt; Appearance page or through Configuration as Code
 * ({@code appearance: chuckNorris:}): facts that administrators add on top of the built-in ones, whether every job
 * shows a fact, and how Chuck's image is shown.
 */
@Extension
@Symbol("chuckNorris")
public final class ChuckNorrisConfiguration extends GlobalConfiguration {

    /** The custom facts, trimmed and without blank lines, so that builds don't parse them each time. */
    private List<String> customFactList = new ArrayList<>();

    /** Whether builds pick only from the custom facts. */
    private boolean customFactsOnly;

    /** Whether every build gets a fact, without the post-build action or the step. */
    private boolean enableForAllJobs;

    /** How tall Chuck's image is. Null in configurations saved before this setting existed, read as medium. */
    private ImageSize imageSize;

    /** Whether the build page and the job page show only the fact, never Chuck's image. */
    private boolean factOnly;

    public ChuckNorrisConfiguration() {
        load();
    }

    /**
     * Gets the configuration.
     * @return the configuration
     */
    public static ChuckNorrisConfiguration get() {
        return ExtensionList.lookupSingleton(ChuckNorrisConfiguration.class);
    }

    /**
     * Gets the configuration when Jenkins is running.
     * @return the configuration, or null outside a running Jenkins
     */
    static ChuckNorrisConfiguration getOrNull() {
        return Jenkins.getInstanceOrNull() == null ? null : get();
    }

    /**
     * Shows this configuration on the Manage Jenkins &gt; Appearance page, since it only changes what builds show.
     * @return the appearance category
     */
    @Override
    public GlobalConfigurationCategory getCategory() {
        return GlobalConfigurationCategory.get(AppearanceCategory.class);
    }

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
        this.customFactList = parse(customFacts);
        save();
    }

    /**
     * Whether builds pick only from the custom facts. Has no effect while there are no custom facts.
     * @return true to use only the custom facts
     */
    public boolean isCustomFactsOnly() {
        return customFactsOnly;
    }

    /**
     * Sets whether builds pick only from the custom facts.
     * @param customFactsOnly true to use only the custom facts
     */
    @DataBoundSetter
    public void setCustomFactsOnly(boolean customFactsOnly) {
        this.customFactsOnly = customFactsOnly;
        save();
    }

    /**
     * Whether every build gets a fact, as if the job had the post-build action or called the step. Builds that already
     * got a fact from either keep it.
     * @return true to show Chuck on every build
     */
    public boolean isEnableForAllJobs() {
        return enableForAllJobs;
    }

    /**
     * Sets whether every build gets a fact.
     * @param enableForAllJobs true to show Chuck on every build
     */
    @DataBoundSetter
    public void setEnableForAllJobs(boolean enableForAllJobs) {
        this.enableForAllJobs = enableForAllJobs;
        save();
    }

    /**
     * Gets how tall Chuck's image is on the build page and the job page.
     * @return the image size, medium unless set
     */
    public ImageSize getImageSize() {
        return imageSize == null ? ImageSize.MEDIUM : imageSize;
    }

    /**
     * Sets how tall Chuck's image is on the build page and the job page.
     * @param imageSize the image size, or null for medium
     */
    @DataBoundSetter
    public void setImageSize(ImageSize imageSize) {
        this.imageSize = imageSize;
        save();
    }

    /**
     * Whether the build page and the job page show only the fact, never Chuck's image. Applies to every build,
     * including builds that ran before it was set.
     * @return true to hide the image
     */
    public boolean isFactOnly() {
        return factOnly;
    }

    /**
     * Sets whether the build page and the job page show only the fact.
     * @param factOnly true to hide the image
     */
    @DataBoundSetter
    public void setFactOnly(boolean factOnly) {
        this.factOnly = factOnly;
        save();
    }

    /**
     * Gets the custom facts, one per non-blank line, trimmed.
     * @return the custom facts
     */
    public List<String> getCustomFactList() {
        return customFactList == null ? Collections.emptyList() : Collections.unmodifiableList(customFactList);
    }

    private static List<String> parse(String customFacts) {
        String text = Util.fixEmptyAndTrim(customFacts);
        List<String> facts = new ArrayList<>();
        if (text == null) {
            return facts;
        }
        for (String line : text.split("\\R")) {
            String fact = line.trim();
            if (!fact.isEmpty()) {
                facts.add(fact);
            }
        }
        return facts;
    }
}
