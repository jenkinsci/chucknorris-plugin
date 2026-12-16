package hudson.plugins.chucknorris.pipeline;

import groovy.lang.GString;
import hudson.plugins.chucknorris.Style;
import org.jenkinsci.plugins.scriptsecurity.sandbox.whitelists.Whitelisted;

/**
 * What the {@code chuckNorris()} step returns: the fact, Chuck's style for the build and a link to his picture.
 * Pipelines read it as {@code def chuck = chuckNorris()}, then {@code chuck.text} and {@code chuck.url}.
 * It is a {@link GString} whose text is the fact, so pipelines written for the step's old {@code String} result keep
 * working: {@code echo chuckNorris()}, {@code "${fact}"}, {@code fact == '...'} and steps that take a text argument.
 */
public final class ChuckNorrisFact extends GString {

    /** serialVersionUID. */
    private static final long serialVersionUID = 1L;

    /** The fact, in the controller's default locale. */
    private final String text;

    /** Chuck's style for the build, such as {@code THUMB_UP}. */
    private final String style;

    /** The absolute URL of Chuck's picture for that style, or null when the Jenkins URL is not set. */
    private final String url;

    ChuckNorrisFact(String text, Style style, String rootUrl) {
        super(new Object[0]);
        this.text = text;
        this.style = style.name();
        this.url = rootUrl == null ? null : rootUrl + "plugin/chucknorris/images/" + style.getImageFile();
    }

    /**
     * The fact, in the controller's default locale.
     * @return the fact
     */
    @Whitelisted
    public String getText() {
        return text;
    }

    /**
     * Chuck's style for the build, the same value as {@code style} in the build's {@code api/json}.
     * @return {@code THUMB_UP}, {@code ALERT}, {@code BAD_ASS} or {@code DISAPPOINTED}
     */
    @Whitelisted
    public String getStyle() {
        return style;
    }

    /**
     * The absolute URL of Chuck's picture, served by the plugin, so it keeps working after the build is deleted.
     * @return the URL, or null when the Jenkins URL is not configured
     */
    @Whitelisted
    public String getUrl() {
        return url;
    }

    /**
     * The fact, as the only part of this {@link GString}.
     * @return the fact
     */
    @Override
    public String[] getStrings() {
        return new String[] {text};
    }

    /**
     * The fact, so a pipeline that printed the step's old {@code String} result prints the same text.
     * @return the fact
     */
    @Whitelisted
    @Override
    public String toString() {
        return text;
    }
}
