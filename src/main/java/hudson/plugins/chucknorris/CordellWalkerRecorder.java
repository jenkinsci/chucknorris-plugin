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

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.FilePath;
import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.tasks.BuildStepMonitor;
import hudson.tasks.Recorder;
import java.io.IOException;
import java.util.Locale;
import java.util.logging.Logger;
import jenkins.tasks.SimpleBuildStep;
import org.kohsuke.stapler.DataBoundConstructor;

/**
 * This class associates a RoundhouseAction to a job or a build. For more info
 * on Cordell Walker, check out <a
 * href="https://www.imdb.com/character/ch0038386/"
 * >https://www.imdb.com/character/ch0038386/</a>.
 * @author cliffano
 */
public class CordellWalkerRecorder extends Recorder implements SimpleBuildStep {

    /**
     * Logger.
     */
    private static final Logger LOGGER = Logger.getLogger(CordellWalkerRecorder.class.getName());

    /**
     * Fact generator. Transient because it holds no state: saving it only added
     * an empty {@code <factGenerator/>} element to each job's config.xml.
     */
    private transient FactGenerator factGenerator;

    /**
     * Constructs a {@link CordellWalkerRecorder} with default
     * {@link FactGenerator}.
     */
    @DataBoundConstructor
    public CordellWalkerRecorder() {
        this(new FactGenerator());
    }

    /**
     * Constructs a {@link CordellWalkerRecorder} with specified
     * {@link FactGenerator}.
     * @param factGenerator
     *            the fact generator
     */
    public CordellWalkerRecorder(final FactGenerator factGenerator) {
        this.factGenerator = factGenerator;
        LOGGER.fine("Chuck Norris is activated");
    }

    /**
     * Recreates the transient {@link FactGenerator} after the recorder is
     * loaded from a job's config.xml.
     * @return this recorder
     */
    protected Object readResolve() {
        if (factGenerator == null) {
            factGenerator = new FactGenerator();
        }
        return this;
    }

    /**
     * Adds RoundhouseAction to the build actions. This is applicable for each
     * build.
     * @param build
     *            the build
     * @param launcher
     *            the launcher
     * @param listener
     *            the listener
     * @return true
     * @throws InterruptedException
     *             when there's an interruption
     * @throws IOException
     *             when there's an IO error
     */
    @Override
    public final boolean perform(final AbstractBuild<?, ?> build, final Launcher launcher, final BuildListener listener)
            throws InterruptedException, IOException {
        perform(build, listener);
        return true;
    }

    /**
     * Adds RoundhouseAction to the run actions. This is applicable for each
     * run.
     * @param run
     *            the run
     * @param workspace
     *            the workspace
     * @param launcher
     *            the launcher
     * @param listener
     *            the listener
     * @throws InterruptedException
     *             when there's an interruption
     * @throws IOException
     *             when there's an IO error
     */
    @Override
    public final void perform(
            @NonNull final Run<?, ?> run,
            @NonNull final FilePath workspace,
            @NonNull final Launcher launcher,
            @NonNull final TaskListener listener)
            throws InterruptedException, IOException {
        perform(run, listener);
    }

    /**
     * Gets the required monitor service.
     * @return the BuildStepMonitor
     */
    @Override
    public final BuildStepMonitor getRequiredMonitorService() {
        return BuildStepMonitor.NONE;
    }

    /**
     * Adds RoundhouseAction to the run actions. This is applicable for each
     * run.
     * @param run
     *            the run
     */
    public void perform(final Run<?, ?> run) {
        perform(run, null);
    }

    /**
     * Adds a RoundhouseAction to the run, replacing any earlier one so that
     * calling the step more than once still shows a single fact, and prints
     * the fact to the build log. The log line is written in the controller's
     * default locale and carries a {@link FactNote}, so the console page shows
     * it in the viewer's locale, like the build page.
     * @param run
     *            the run
     * @param listener
     *            the listener to print the fact to, may be {@code null}
     * @return the fact, in the controller's default locale
     */
    public String perform(final Run<?, ?> run, final TaskListener listener) {
        Style style = Style.get(run.getResult());
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.getOrNull();
        String customFact = config == null
                ? null
                : factGenerator.randomCustomFact(config.getCustomFactList(), config.isCustomFactsOnly());
        run.removeActions(RoundhouseAction.class);
        if (customFact != null) {
            // A custom fact is shown as written in every language, so its log line needs no FactNote.
            run.addAction(new RoundhouseAction(style, customFact));
            if (listener != null) {
                listener.getLogger()
                        .println(Messages._CordellWalkerRecorder_FactLog(customFact)
                                .toString(Locale.getDefault()));
            }
            return customFact;
        }
        int factIndex = factGenerator.randomIndex(run.getResult());
        run.addAction(new RoundhouseAction(style, factIndex));
        String fact = FactGenerator.getFact(factIndex, Locale.getDefault());
        if (listener != null) {
            String line = Messages._CordellWalkerRecorder_FactLog(fact).toString(Locale.getDefault());
            listener.getLogger().println(FactNote.encodeTo(factIndex, line));
        }
        return fact;
    }
}
