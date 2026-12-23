/**
 * Copyright (c) 2009 Cliffano Subagio
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package hudson.plugins.chucknorris;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import hudson.model.Action;
import hudson.model.Result;
import hudson.model.Run;
import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import jenkins.model.RunAction2;
import jenkins.tasks.SimpleBuildStep.LastBuildAction;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;
import org.kohsuke.stapler.Stapler;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.export.Exported;
import org.kohsuke.stapler.export.ExportedBean;

/**
 * {@link RoundhouseAction} keeps the style and fact associated with the action.
 * For more info, please watch <a
 * href="https://www.youtube.com/watch?v=Vb7lnpk3tRY"
 * >https://www.youtube.com/watch?v=Vb7lnpk3tRY</a>
 * <p>The style, fact and fact index are exported to the remote API, so a build's
 * {@code api/json} carries them for dashboards, chat bots and build monitors.
 * @author cliffano
 */
@ExportedBean
public final class RoundhouseAction implements RunAction2, LastBuildAction {

    /**
     * The style - for backward compatibility to version 0.2.
     */
    private Style style;

    /**
     * The style.
     */
    private Style mStyle;

    /**
     * The fact - for backward compatibility to version 0.2.
     */
    private String fact;

    /**
     * The fact.
     */
    private String mFact;

    /**
     * The fact index for locale-aware lookup. {@code null} means legacy (no index stored).
     */
    private Integer mFactIndex;

    /**
     * Whether the build page and the job page hide Chuck's image (the step's {@code showImage: false}). Stored the
     * negative way round so that builds saved before this field existed still show the image.
     */
    private boolean mHideImage;

    /**
     * The run
     */
    private transient Run<?, ?> mRun;

    /**
     * Constructs a RoundhouseAction with specified style and fact.
     * @param style
     *            the style
     * @param factIndex
     *            the fact index for locale-aware lookup
     */
    public RoundhouseAction(final Style style, final int factIndex) {
        super();
        this.mStyle = style;
        this.mFactIndex = factIndex;
    }

    /**
     * Constructs a RoundhouseAction with a custom fact. The fact's text is stored with the build, so the build keeps
     * it when the custom facts change, and it is shown as written in every language.
     * @param style
     *            the style
     * @param customFact
     *            the custom fact
     */
    public RoundhouseAction(final Style style, final String customFact) {
        super();
        this.mStyle = style;
        this.mFact = customFact;
    }

    /**
     * Gets the action display name.
     * @return the display name
     */
    @Override
    public String getDisplayName() {
        return "Chuck Norris";
    }

    /**
     * This action doesn't provide any icon file.
     * @return null
     */
    @Override
    public String getIconFileName() {
        return null;
    }

    /**
     * Gets the URL name for this action.
     * @return the URL name
     */
    @Override
    public String getUrlName() {
        return "chucknorris";
    }

    /**
     * Gets the Chuck Norris style.
     * @return the style
     */
    // TODO : check infra statistics to see if someone still has chucknorris in 0.2...
    @SuppressFBWarnings(
            value = "UWF_UNWRITTEN_FIELD",
            justification = "that field could have been deserialized from old <= 0.2")
    @Exported(visibility = 2)
    public Style getStyle() {
        Style theStyle;
        if (mRun != null) {
            Result result = mRun.getResult();
            if (result == null && mRun.isBuilding()) {
                theStyle = Style.THUMB_UP;
            } else {
                theStyle = Style.get(result);
            }
        } else if (mStyle != null) {
            theStyle = mStyle;
        } else {
            theStyle = style;
        }
        return theStyle;
    }
    /**
     * Whether the build page and the job page show Chuck's image next to the fact. Used by {@code summary.jelly} and
     * {@code jobMain.jelly}.
     * @return false if the step was called with {@code showImage: false}, or if <em>Fact only</em> is set under
     *     Manage Jenkins &gt; Appearance &gt; Chuck Norris
     */
    public boolean isShowImage() {
        if (mHideImage) {
            return false;
        }
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.getOrNull();
        return config == null || !config.isFactOnly();
    }

    /**
     * Gets how tall Chuck's image is, from Manage Jenkins &gt; Appearance &gt; Chuck Norris. Used by
     * {@code summary.jelly} and {@code jobMain.jelly}.
     * @return the image size, medium outside a running Jenkins
     */
    @Restricted(NoExternalUse.class)
    public ImageSize getImageSize() {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.getOrNull();
        return config == null ? ImageSize.MEDIUM : config.getImageSize();
    }

    /**
     * Sets whether the build page and the job page show Chuck's image.
     * @param showImage false to show only the fact
     */
    public void setShowImage(boolean showImage) {
        this.mHideImage = !showImage;
    }

    /**
     * Gets the fact index for locale-aware lookup in Jelly templates.
     * @return the fact index, or null for legacy builds
     */
    @Exported(visibility = 2)
    public Integer getFactIndex() {
        return mFactIndex;
    }

    /**
     * Gets the Chuck Norris fact.
     * @return the fact
     */
    @Exported(visibility = 2)
    public String getFact() {
        if (mFactIndex != null) {
            return FactGenerator.getFact(mFactIndex, viewerLocale());
        }
        if (mFact != null) {
            return mFact;
        }
        return fact;
    }

    /**
     * Gets Chuck's comment on the streak that ends with this build, such as "10 green builds in a row. Chuck
     * approves.", in the viewer's language.
     * @return the message, or null when there is no streak worth a comment
     */
    @CheckForNull
    public String getStreak() {
        return mRun == null ? null : Streak.describe(mRun, viewerLocale());
    }

    /** Alternative text for the build image, localized for the viewer. */
    public String getImageAltText() {
        return getStyle().getAltText(viewerLocale());
    }

    /** The language of the person viewing the page, or the default locale outside a request. */
    private static Locale viewerLocale() {
        StaplerRequest2 req = Stapler.getCurrentRequest2();
        return req != null ? req.getLocale() : Locale.getDefault();
    }

    /**
     * Returns this action as a collection of all project actions.
     *
     * Default jenkins behavior is to get the action on the last successful build (Stable or Unstable)
     * while we want the last completed build (Stable, Unstable or Failure).
     *
     * @return the project actions
     */
    @Override
    public Collection<? extends Action> getProjectActions() {
        if (mRun != null) {
            Run<?, ?> lastBuild = mRun.getParent().getLastCompletedBuild();
            if (lastBuild != null) {
                return lastBuild.getActions(RoundhouseAction.class);
            }
        }
        return Collections.singletonList(this);
    }

    @Override
    public void onAttached(Run<?, ?> r) {
        this.mRun = r;
    }

    @Override
    public void onLoad(Run<?, ?> r) {
        this.mRun = r;
    }
}
