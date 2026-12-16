package hudson.plugins.chucknorris.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.Result;
import hudson.plugins.chucknorris.RoundhouseAction;
import jenkins.model.JenkinsLocationConfiguration;
import org.htmlunit.Page;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.jenkinsci.plugins.workflow.test.steps.SemaphoreStep;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.JenkinsSessionExtension;

/**
 * What the {@code chuckNorris} step returns: the fact, Chuck's style and a link to his picture (#312).
 * Every script runs in the Groovy sandbox, as most Jenkinsfiles do.
 */
class ChuckNorrisStepReturnTest {

    @RegisterExtension
    private final JenkinsSessionExtension sessions = new JenkinsSessionExtension();

    @Test
    void returnsTheTextStyleAndAPictureUrlThatOutlivesTheBuild() throws Throwable {
        sessions.then(j -> {
            WorkflowRun run = build(
                    j,
                    "def chuck = chuckNorris()\n"
                            + "echo \"text=${chuck.text}\"\n"
                            + "echo \"style=${chuck.style}\"\n"
                            + "echo \"url=${chuck.url}\"\n");
            RoundhouseAction action = run.getAction(RoundhouseAction.class);
            assertNotNull(action);
            String url = j.getURL() + "plugin/chucknorris/images/thumb_up.png";
            String log = JenkinsRule.getLog(run);
            assertTrue(log.contains("text=" + action.getFact()), log);
            assertTrue(log.contains("style=THUMB_UP"), log);
            assertTrue(log.contains("url=" + url), log);

            run.delete();
            try (JenkinsRule.WebClient wc = j.createWebClient()) {
                Page picture = wc.getPage(url);
                assertEquals(200, picture.getWebResponse().getStatusCode());
                assertEquals("image/png", picture.getWebResponse().getContentType());
            }
        });
    }

    @Test
    void theStyleAndPictureFollowAFailedBuild() throws Throwable {
        sessions.then(j -> {
            WorkflowJob p = j.createProject(WorkflowJob.class);
            p.setDefinition(new CpsFlowDefinition(
                    "currentBuild.result = 'FAILURE'\n"
                            + "def chuck = chuckNorris()\n"
                            + "echo \"style=${chuck.style} url=${chuck.url}\"\n",
                    true));
            WorkflowRun run = j.assertBuildStatus(Result.FAILURE, p.scheduleBuild2(0));
            j.assertLogContains("style=BAD_ASS url=" + j.getURL() + "plugin/chucknorris/images/bad_ass.png", run);
        });
    }

    @Test
    void printingTheResultStillPrintsTheFact() throws Throwable {
        sessions.then(j -> {
            WorkflowRun run = build(
                    j,
                    "def fact = chuckNorris(quiet: true)\n"
                            + "echo \"Today's wisdom: ${fact}\"\n"
                            + "echo fact.toString()\n"
                            + "echo fact\n"
                            + "echo(\"plain: \" + fact)\n"
                            + "if (fact != fact.text) { error 'fact does not equal its text' }\n");
            String fact = run.getAction(RoundhouseAction.class).getFact();
            String log = JenkinsRule.getLog(run);
            assertTrue(log.contains("Today's wisdom: " + fact), log);
            assertEquals(2, log.lines().filter(fact::equals).count(), log);
            assertTrue(log.contains("plain: " + fact), log);
        });
    }

    @Test
    void theUrlIsNullWhenTheJenkinsUrlIsNotSet() throws Throwable {
        sessions.then(j -> {
            JenkinsLocationConfiguration.get().setUrl(null);
            WorkflowRun run = build(j, "def chuck = chuckNorris()\necho \"url=${chuck.url}\"\n");
            j.assertLogContains("url=null", run);
        });
    }

    @Test
    void theResultSurvivesARestart() throws Throwable {
        sessions.then(j -> {
            WorkflowJob p = j.createProject(WorkflowJob.class, "p");
            p.setDefinition(new CpsFlowDefinition(
                    "def chuck = chuckNorris(quiet: true)\n"
                            + "semaphore 'wait'\n"
                            + "echo \"after restart: ${chuck.text} / ${chuck.style}\"\n",
                    true));
            WorkflowRun run = p.scheduleBuild2(0).waitForStart();
            SemaphoreStep.waitForStart("wait/1", run);
        });
        sessions.then(j -> {
            WorkflowRun run =
                    j.jenkins.getItemByFullName("p", WorkflowJob.class).getBuildByNumber(1);
            SemaphoreStep.success("wait/1", null);
            j.assertBuildStatusSuccess(j.waitForCompletion(run));
            j.assertLogContains(
                    "after restart: " + run.getAction(RoundhouseAction.class).getFact() + " / THUMB_UP", run);
        });
    }

    private static WorkflowRun build(JenkinsRule j, String script) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class);
        p.setDefinition(new CpsFlowDefinition(script, true));
        return j.buildAndAssertSuccess(p);
    }
}
