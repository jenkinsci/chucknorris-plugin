package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.Run;
import java.util.List;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.FailureBuilder;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Builds pick a built-in fact that matches their result: a success fact for a successful build, a failure fact for a
 * failed one. Custom facts are picked for any result.
 */
@WithJenkins
class ResultFactsTest {

    private JenkinsRule j;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        j = rule;
    }

    @Test
    void aSuccessfulFreestyleBuildGetsASuccessFact() throws Exception {
        FreeStyleProject project = j.createFreeStyleProject("p");
        project.getPublishersList().add(new CordellWalkerRecorder());

        FreeStyleBuild build = j.buildAndAssertSuccess(project);

        assertFactIn(Result.SUCCESS, build);
    }

    @Test
    void aFailedFreestyleBuildGetsAFailureFact() throws Exception {
        FreeStyleProject project = j.createFreeStyleProject("p");
        project.getBuildersList().add(new FailureBuilder());
        project.getPublishersList().add(new CordellWalkerRecorder());

        FreeStyleBuild build = j.buildAndAssertStatus(Result.FAILURE, project);

        assertFactIn(Result.FAILURE, build);
    }

    @Test
    void aPassingPipelineGetsASuccessFactInPost() throws Exception {
        WorkflowRun build = j.buildAndAssertSuccess(pipeline("echo 'ok'"));

        assertFactIn(Result.SUCCESS, build);
    }

    @Test
    void aFailingPipelineGetsAFailureFactInPost() throws Exception {
        WorkflowRun build = j.buildAndAssertStatus(Result.FAILURE, pipeline("error 'boom'"));

        assertFactIn(Result.FAILURE, build);
    }

    @Test
    void customFactsAreNotFilteredByTheBuildResult() throws Exception {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.get();
        config.setCustomFacts("Chuck Norris fixes the build before it breaks.");
        config.setCustomFactsOnly(true);
        FreeStyleProject project = j.createFreeStyleProject("p");
        project.getBuildersList().add(new FailureBuilder());
        project.getPublishersList().add(new CordellWalkerRecorder());

        FreeStyleBuild build = j.buildAndAssertStatus(Result.FAILURE, project);

        RoundhouseAction action = build.getAction(RoundhouseAction.class);
        assertEquals("Chuck Norris fixes the build before it breaks.", action.getFact());
        assertNull(action.getFactIndex(), "a custom fact, not a built-in one");
    }

    @Test
    void newFactKeepsToTheFactsOfTheBuildResult() {
        for (Result result : new Result[] {Result.SUCCESS, Result.FAILURE}) {
            Run<?, ?> run = mock(Run.class);
            doReturn(result).when(run).getResult();
            RoundhouseAction action = new RoundhouseAction(Style.get(result), 0);
            action.onAttached(run);
            List<Integer> pool = FactGenerator.factsFor(result);

            for (int i = 0; i < 200; i++) {
                action.pickNewFact(new FactGenerator(), null);
                assertTrue(
                        pool.contains(action.getFactIndex()), action.getFactIndex() + " is not a " + result + " fact");
            }
        }
    }

    private WorkflowJob pipeline(String step) throws Exception {
        WorkflowJob job = j.createProject(WorkflowJob.class, "p");
        job.setDefinition(new CpsFlowDefinition(
                "pipeline {\n"
                        + "  agent none\n"
                        + "  stages { stage('build') { steps { " + step + " } } }\n"
                        + "  post { always { chuckNorris() } }\n"
                        + "}\n",
                true));
        return job;
    }

    private static void assertFactIn(Result result, Run<?, ?> build) {
        Integer index = build.getAction(RoundhouseAction.class).getFactIndex();
        List<Integer> pool = FactGenerator.factsFor(result);
        assertTrue(pool.contains(index), "fact " + index + " is not a " + result + " fact: " + pool);
        assertEquals(Style.get(result), build.getAction(RoundhouseAction.class).getStyle());
    }
}
