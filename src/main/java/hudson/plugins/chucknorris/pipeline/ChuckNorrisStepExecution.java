package hudson.plugins.chucknorris.pipeline;

import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.plugins.chucknorris.CordellWalkerRecorder;
import hudson.plugins.chucknorris.RoundhouseAction;
import hudson.plugins.chucknorris.Style;
import jenkins.model.Jenkins;
import org.jenkinsci.plugins.workflow.steps.StepContext;
import org.jenkinsci.plugins.workflow.steps.SynchronousNonBlockingStepExecution;

public class ChuckNorrisStepExecution extends SynchronousNonBlockingStepExecution<ChuckNorrisFact> {

    /** serialVersionUID. */
    private static final long serialVersionUID = 1L;

    /** Whether to leave the fact out of the build log. */
    private final boolean quiet;

    /** Whether the build page and the job page show Chuck's image. */
    private final boolean showImage;

    ChuckNorrisStepExecution(StepContext context, boolean quiet, boolean showImage) {
        super(context);
        this.quiet = quiet;
        this.showImage = showImage;
    }

    /**
     * Attaches Chuck Norris to the run and, unless {@code quiet}, prints the fact to the build log.
     * @return the fact, Chuck's style and a link to his picture, e.g. {@code def chuck = chuckNorris()}
     */
    @Override
    protected ChuckNorrisFact run() throws Exception {
        TaskListener listener = getContext().get(TaskListener.class);
        Run<?, ?> run = getContext().get(Run.class);

        if (!quiet) {
            listener.getLogger().println(SubmittingNote.encodeLine());
        }

        CordellWalkerRecorder recorder = new CordellWalkerRecorder();
        String fact = recorder.perform(run, quiet ? null : listener);
        RoundhouseAction action = run.getAction(RoundhouseAction.class);
        Style style = Style.get(run.getResult());
        if (action != null) {
            action.setShowImage(showImage);
            style = action.getStyle();
        }
        return new ChuckNorrisFact(fact, style, Jenkins.get().getRootUrl());
    }
}
