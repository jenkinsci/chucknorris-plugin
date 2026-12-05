package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.*;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Run;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * The controller-wide settings on Manage Jenkins &gt; Appearance &gt; Chuck Norris: enable for all jobs, image size
 * and fact only.
 */
@WithJenkins
class GlobalSettingsTest {

    private static final String FACT_LINE = "You know what? ";

    private JenkinsRule j;
    private ChuckNorrisConfiguration config;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        j = rule;
        config = ChuckNorrisConfiguration.get();
    }

    @Test
    void theDefaultsKeepTodaysBehaviour() throws Exception {
        assertFalse(config.isEnableForAllJobs());
        assertEquals(ImageSize.MEDIUM, config.getImageSize());
        assertFalse(config.isFactOnly());

        FreeStyleBuild without = j.buildAndAssertSuccess(j.createFreeStyleProject());
        assertNull(without.getAction(RoundhouseAction.class), "a job without Chuck still gets no fact");

        FreeStyleBuild with = buildWithChuck();
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertEquals("chuck-image--medium", imageSizeClass(wc.getPage(with)));
        }
    }

    @Test
    void aConfigurationSavedBeforeTheseSettingsLoadsWithTheDefaults() throws Exception {
        File file = new File(j.jenkins.getRootDir(), ChuckNorrisConfiguration.class.getName() + ".xml");
        Files.writeString(
                file.toPath(),
                "<?xml version='1.1' encoding='UTF-8'?>\n"
                        + "<hudson.plugins.chucknorris.ChuckNorrisConfiguration>\n"
                        + "  <customFactList>\n"
                        + "    <string>An old fact.</string>\n"
                        + "  </customFactList>\n"
                        + "  <customFactsOnly>true</customFactsOnly>\n"
                        + "</hudson.plugins.chucknorris.ChuckNorrisConfiguration>\n",
                StandardCharsets.UTF_8);

        ChuckNorrisConfiguration loaded = new ChuckNorrisConfiguration();

        assertEquals(List.of("An old fact."), loaded.getCustomFactList());
        assertTrue(loaded.isCustomFactsOnly());
        assertFalse(loaded.isEnableForAllJobs());
        assertEquals(ImageSize.MEDIUM, loaded.getImageSize());
        assertFalse(loaded.isFactOnly());
    }

    @Test
    void settingsSurviveASaveOfTheAppearancePage() throws Exception {
        config.setEnableForAllJobs(true);
        config.setImageSize(ImageSize.LARGE);
        config.setFactOnly(true);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlForm form = wc.goTo("manage/appearance").getFormByName("config");
            assertTrue(form.getInputByName("_.enableForAllJobs").isChecked());
            assertEquals(
                    "LARGE",
                    form.getSelectByName("imageSize")
                            .getSelectedOptions()
                            .get(0)
                            .getValueAttribute());
            assertTrue(form.getInputByName("_.factOnly").isChecked());
            j.submit(form);
        }

        assertTrue(config.isEnableForAllJobs());
        assertEquals(ImageSize.LARGE, config.getImageSize());
        assertTrue(config.isFactOnly());
    }

    @Test
    void settingsAreChangedFromTheAppearancePageAndSaved() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlForm form = wc.goTo("manage/appearance").getFormByName("config");
            form.getInputByName("_.enableForAllJobs").setChecked(true);
            form.getSelectByName("imageSize").setSelectedAttribute("SMALL", true);
            form.getInputByName("_.factOnly").setChecked(true);
            j.submit(form);
        }

        ChuckNorrisConfiguration reloaded = new ChuckNorrisConfiguration();
        assertTrue(reloaded.isEnableForAllJobs());
        assertEquals(ImageSize.SMALL, reloaded.getImageSize());
        assertTrue(reloaded.isFactOnly());
    }

    @Test
    void enableForAllJobsGivesAFreestyleBuildAFact() throws Exception {
        config.setEnableForAllJobs(true);

        FreeStyleProject project = j.createFreeStyleProject();
        FreeStyleBuild build = j.buildAndAssertSuccess(project);

        RoundhouseAction action = build.getAction(RoundhouseAction.class);
        assertNotNull(action, "the build should get a fact without the post-build action");
        assertEquals(1, countFactLines(build));
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(build);
            assertTrue(page.asNormalizedText().contains(action.getFact()), "the build page shows the fact");
            assertEquals(1, chuckImages(page).size(), "the build page shows the image");
        }

        project._getRuns().purgeCache();
        Run<?, ?> reloaded = project.getBuildByNumber(build.getNumber());
        assertNotSame(build, reloaded);
        assertNotNull(reloaded.getAction(RoundhouseAction.class), "the fact is saved with the build");
    }

    @Test
    void enableForAllJobsGivesAPipelineWithoutTheStepAFact() throws Exception {
        config.setEnableForAllJobs(true);

        WorkflowRun run = pipeline("echo 'no Chuck here'");

        assertNotNull(run.getAction(RoundhouseAction.class), "the run should get a fact without the step");
        assertEquals(1, countFactLines(run));
    }

    @Test
    void enableForAllJobsLeavesAFactFromThePostBuildActionAlone() throws Exception {
        config.setEnableForAllJobs(true);

        FreeStyleBuild build = buildWithChuck();

        assertEquals(1, build.getActions(RoundhouseAction.class).size());
        assertEquals(1, countFactLines(build), "the fact is logged once");
    }

    @Test
    void enableForAllJobsKeepsTheStepsFactAndOptions() throws Exception {
        config.setEnableForAllJobs(true);

        WorkflowRun run = pipeline("echo \"returned: ${chuckNorris(showImage: false)}\"");

        List<RoundhouseAction> actions = run.getActions(RoundhouseAction.class);
        assertEquals(1, actions.size());
        assertFalse(actions.get(0).isShowImage(), "the step's showImage: false is kept");
        assertEquals(1, countFactLines(run), "the fact is logged once");
        j.assertLogContains("returned: " + actions.get(0).getFact(), run);
    }

    @Test
    void imageSizeIsUsedOnTheBuildPageAndTheJobPage() throws Exception {
        FreeStyleBuild build = buildWithChuck();

        for (ImageSize size : ImageSize.values()) {
            config.setImageSize(size);
            try (JenkinsRule.WebClient wc = j.createWebClient()) {
                assertEquals(size.getCssClass(), imageSizeClass(wc.getPage(build)), "build page, " + size);
                assertEquals(size.getCssClass(), imageSizeClass(wc.getPage(build.getParent())), "job page, " + size);
            }
        }
    }

    @Test
    void factOnlyHidesTheImageOfOlderBuildsUntilItIsCleared() throws Exception {
        FreeStyleBuild build = buildWithChuck();
        String fact = build.getAction(RoundhouseAction.class).getFact();

        config.setFactOnly(true);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage buildPage = wc.getPage(build);
            assertTrue(buildPage.asNormalizedText().contains(fact), "the build page still shows the fact");
            assertTrue(chuckImages(buildPage).isEmpty(), "no image on the build page");
            assertTrue(chuckImages(wc.getPage(build.getParent())).isEmpty(), "no image on the job page");
        }

        config.setFactOnly(false);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertEquals(1, chuckImages(wc.getPage(build)).size(), "the image is back on the build page");
        }
    }

    @Test
    void factOnlyHidesTheImageOfAStepThatAsksForIt() throws Exception {
        config.setFactOnly(true);

        WorkflowRun run = pipeline("chuckNorris(showImage: true)");

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertTrue(chuckImages(wc.getPage(run)).isEmpty());
        }
    }

    private FreeStyleBuild buildWithChuck() throws Exception {
        FreeStyleProject project = j.createFreeStyleProject();
        project.getPublishersList().add(new CordellWalkerRecorder());
        return j.buildAndAssertSuccess(project);
    }

    private WorkflowRun pipeline(String script) throws Exception {
        WorkflowJob job = j.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition(script, true));
        return j.buildAndAssertSuccess(job);
    }

    private static long countFactLines(Run<?, ?> run) throws Exception {
        return JenkinsRule.getLog(run)
                .lines()
                .filter(l -> l.contains(FACT_LINE))
                .count();
    }

    private static List<HtmlImage> chuckImages(HtmlPage page) {
        return page.getByXPath("//img[contains(concat(' ', @class, ' '), ' chuck-image ')]");
    }

    private static String imageSizeClass(HtmlPage page) {
        List<HtmlImage> images = chuckImages(page);
        assertEquals(1, images.size(), "expected exactly one Chuck image");
        for (String cssClass : images.get(0).getAttribute("class").split("\\s+")) {
            if (cssClass.startsWith("chuck-image--")) {
                return cssClass;
            }
        }
        return null;
    }
}
