package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import hudson.EnvVars;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.TaskListener;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.FailureBuilder;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class ChuckNorrisEnvironmentContributorTest {

    @Test
    void leavesBothVariablesUnsetWithoutAFact(JenkinsRule j) throws Exception {
        FreeStyleBuild build = j.buildAndAssertSuccess(j.createFreeStyleProject());

        EnvVars env = build.getEnvironment(TaskListener.NULL);

        assertFalse(env.containsKey("CHUCK_NORRIS_FACT"));
        assertFalse(env.containsKey("CHUCK_NORRIS_MOOD"));
    }

    @Test
    void exposesTheCustomFactAndSuccessfulBuildMood(JenkinsRule j) throws Exception {
        FreeStyleBuild build = j.buildAndAssertSuccess(j.createFreeStyleProject());
        String fact = "Chuck Norris can divide by zero.";
        build.addAction(new RoundhouseAction(Style.THUMB_UP, fact));

        EnvVars env = build.getEnvironment(TaskListener.NULL);

        assertEquals(fact, env.get("CHUCK_NORRIS_FACT"));
        assertEquals("THUMB_UP", env.get("CHUCK_NORRIS_MOOD"));
    }

    @Test
    void exposesTheStoredBuiltInFactAndFailedBuildMood(JenkinsRule j) throws Exception {
        FreeStyleProject project = j.createFreeStyleProject();
        project.getBuildersList().add(new FailureBuilder());
        FreeStyleBuild build = j.assertBuildStatus(Result.FAILURE, project.scheduleBuild2(0));

        int factIndex = 5;
        build.addAction(new RoundhouseAction(Style.BAD_ASS, factIndex));

        EnvVars env = build.getEnvironment(TaskListener.NULL);

        assertEquals(FactGenerator.getFact(factIndex, Locale.getDefault()), env.get("CHUCK_NORRIS_FACT"));
        assertEquals("BAD_ASS", env.get("CHUCK_NORRIS_MOOD"));
    }
}
