package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.*;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Job;
import hudson.model.Result;
import hudson.model.Run;
import java.util.List;
import java.util.Locale;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.FailureBuilder;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Renders the real build and project pages to check the Jelly views.
 */
@WithJenkins
class RoundhouseActionPageTest {

    private JenkinsRule j;
    private FreeStyleProject project;
    private FreeStyleBuild build;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        project = j.createFreeStyleProject("p");
        project.getPublishersList().add(new CordellWalkerRecorder());
        build = j.buildAndAssertSuccess(project);
    }

    @Test
    void buildPageShowsFactAndImage() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "en");
            HtmlPage page = wc.getPage(build);

            String fact = FactGenerator.getFact(factIndex(), Locale.ENGLISH);
            assertTrue(page.asNormalizedText().contains(fact), "fact should be on the build page");
            HtmlImage image = assertChuckImage(page, Style.THUMB_UP);
            assertEquals("Chuck approves", image.getAttribute("alt"));
        }
    }

    @Test
    void projectPageShowsFactAndImage() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "en");
            HtmlPage page = wc.getPage(project);

            String fact = FactGenerator.getFact(factIndex(), Locale.ENGLISH);
            assertTrue(page.asNormalizedText().contains(fact), "fact should be on the project page");
            HtmlImage image = assertChuckImage(page, Style.THUMB_UP);
            assertEquals("Chuck approves", image.getAttribute("alt"));
        }
    }

    @Test
    void projectPageShowsFactAndImageWhenTheOnlyBuildFailed() throws Exception {
        FreeStyleProject failing = j.createFreeStyleProject("failing");
        failing.getBuildersList().add(new FailureBuilder());
        failing.getPublishersList().add(new CordellWalkerRecorder());

        assertProjectPageShowsChuckOnce(failing, j.buildAndAssertStatus(Result.FAILURE, failing), Style.BAD_ASS);
    }

    @Test
    void projectPageShowsFactAndImageWhenTheOnlyPipelineBuildFailed() throws Exception {
        WorkflowJob failing = j.createProject(WorkflowJob.class, "failing");
        failing.setDefinition(new CpsFlowDefinition("try { error 'boom' } finally { chuckNorris() }", true));

        assertProjectPageShowsChuckOnce(failing, j.buildAndAssertStatus(Result.FAILURE, failing), Style.BAD_ASS);
    }

    @Test
    void projectPageShowsChuckOnceAfterASuccessfulBuild() throws Exception {
        assertProjectPageShowsChuckOnce(project, build, Style.THUMB_UP);
    }

    private void assertProjectPageShowsChuckOnce(Job<?, ?> job, Run<?, ?> lastBuild, Style style) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "en");
            HtmlPage page = wc.getPage(job);

            List<org.htmlunit.html.DomElement> facts = page.getByXPath("//div[@class='chuck-floating__fact']/span");
            assertEquals(1, facts.size(), "expected exactly one fact");
            assertEquals(
                    FactGenerator.getFact(
                            lastBuild.getAction(RoundhouseAction.class).getFactIndex(), Locale.ENGLISH),
                    facts.get(0).getTextContent().trim());
            assertChuckImage(page, style);
        }
    }

    /**
     * On the project page the fact stays in the right-hand column, and the image sits in the main area (next to the
     * test results and permalinks), not under the fact.
     */
    @Test
    void projectPageShowsImageInMainArea() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(project);

            assertEquals(
                    1,
                    page.getByXPath("//div[@class='chuck-job-image']/img[contains(@class, 'chuck-image')]")
                            .size(),
                    "image should be in the main area");
            assertEquals(
                    0,
                    page.getByXPath("//div[@class='chuck-floating']//img[contains(@class, 'chuck-image')]")
                            .size(),
                    "image should not be under the fact in the right-hand column");
        }
    }

    /**
     * The image is part of the plugin's own markup, so it must be there without any script and without relying on
     * Jenkins' page layout (such as the {@code #main-panel} element).
     */
    @Test
    void imageIsRenderedWithoutJavaScript() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.setJavaScriptEnabled(false);
            HtmlPage page = wc.getPage(build);

            assertChuckImage(page, Style.THUMB_UP);
        }
    }

    /**
     * On the build page the image sits in a {@code chuck-build-image} wrapper, which the stylesheet pins to the
     * bottom-right corner so it does not push down the content after the summary table.
     */
    @Test
    void buildPageImageIsInBottomRightWrapper() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(build);

            assertEquals(
                    1,
                    page.getByXPath("//div[@class='chuck-build-image']/img[contains(@class, 'chuck-image')]")
                            .size());
        }
    }

    @Test
    void imageFollowsBuildResult() throws Exception {
        project.getBuildersList().add(new FailureBuilder());
        FreeStyleBuild failed = j.buildAndAssertStatus(Result.FAILURE, project);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "en");
            HtmlPage page = wc.getPage(failed);
            HtmlImage image = assertChuckImage(page, Style.BAD_ASS);
            assertEquals("Chuck is ready for action", image.getAttribute("alt"));
        }
    }

    @Test
    void buildPageShowsTheStreakUnderTheFact() throws Exception {
        j.buildAndAssertSuccess(project);
        FreeStyleBuild third = j.buildAndAssertSuccess(project);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "en");
            HtmlPage page = wc.getPage(third);
            assertEquals(List.of("3 green builds in a row. Chuck approves."), streaks(page));
            String fact = FactGenerator.getFact(
                    third.getAction(RoundhouseAction.class).getFactIndex(), Locale.ENGLISH);
            assertEquals(
                    List.of(fact, "3 green builds in a row. Chuck approves."),
                    page
                            .<org.htmlunit.html.DomElement>getByXPath(
                                    "//tr[@class='chuck-summary']/td[@class='chuck-fact']/*")
                            .stream()
                            .map(element -> element.getTextContent().trim())
                            .toList(),
                    "the fact should precede the streak in document order");
            assertEquals(List.of(), streaks(wc.getPage(build)), "the first build has no streak");
        }
    }

    @Test
    void projectPageShowsTheStreakOfTheLastCompletedBuild() throws Exception {
        project.getBuildersList().add(new FailureBuilder());
        j.buildAndAssertStatus(Result.FAILURE, project);
        j.buildAndAssertStatus(Result.FAILURE, project);
        j.buildAndAssertStatus(Result.FAILURE, project);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertEquals(List.of("3 failures in a row. Chuck is losing patience."), streaks(wc.getPage(project)));
        }

        project.getBuildersList().clear();
        FreeStyleBuild green = j.buildAndAssertSuccess(project);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertEquals(List.of("Back to green after 3 failures."), streaks(wc.getPage(project)));
            assertEquals(List.of("Back to green after 3 failures."), streaks(wc.getPage(green)));
        }
    }

    @Test
    void streakUsesBrowserLocale() throws Exception {
        j.buildAndAssertSuccess(project);
        FreeStyleBuild third = j.buildAndAssertSuccess(project);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "de");
            assertEquals(List.of("3 grüne Builds in Folge. Chuck ist zufrieden."), streaks(wc.getPage(third)));
        }
    }

    private static List<String> streaks(HtmlPage page) {
        return page.<org.htmlunit.html.DomElement>getByXPath("//div[@class='chuck-streak']").stream()
                .map(e -> e.getTextContent().trim())
                .toList();
    }

    private HtmlImage assertChuckImage(HtmlPage page, Style style) throws Exception {
        List<HtmlImage> images = page.getByXPath("//img[contains(@class, 'chuck-image')]");
        assertEquals(1, images.size(), "expected exactly one Chuck image");
        HtmlImage image = images.get(0);
        assertTrue(image.getAttribute("class").contains(style.getCssClass()), image.getAttribute("class"));
        assertTrue(
                image.getSrcAttribute().endsWith("/plugin/chucknorris/images/" + style.getImageFile()),
                image.getSrcAttribute());
        assertEquals(
                200,
                page.getWebClient()
                        .getPage(page.getFullyQualifiedUrl(image.getSrcAttribute()))
                        .getWebResponse()
                        .getStatusCode());
        return image;
    }

    @Test
    void buildPageUsesBrowserLocale() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "de");
            HtmlPage page = wc.getPage(build);

            String fact = FactGenerator.getFact(factIndex(), Locale.GERMAN);
            assertTrue(page.asNormalizedText().contains(fact), "German fact should be on the build page");
            assertEquals(
                    "Chuck ist zufrieden",
                    assertChuckImage(page, Style.THUMB_UP).getAttribute("alt"));
        }
    }

    @Test
    void viewsHaveNoInlineStyleBlocks() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            List<HtmlPage> pages = List.of(wc.getPage(build), wc.getPage(project));

            for (HtmlPage page : pages) {
                assertTrue(
                        page.getByXPath("//style[contains(., 'chuck-')]").isEmpty(),
                        "Chuck Norris styles should be loaded from the external stylesheet");

                assertTrue(
                        page.getByXPath("//*[@style and (contains(@class, 'chuck-') "
                                        + "or ancestor::*[contains(@class, 'chuck-')])]")
                                .isEmpty(),
                        "Chuck Norris markup should not use inline style attributes");

                assertFalse(
                        page.getByXPath(
                                        "//link[@rel='stylesheet' and contains(@href, '/plugin/chucknorris/css/chucknorris.css')]")
                                .isEmpty(),
                        "the external Chuck Norris stylesheet should be linked");
            }
        }
    }

    @Test
    void buildPageContainsFactRowAndStylesheetLink() throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(build);

            List<org.htmlunit.html.DomElement> summaryRows =
                    page.getByXPath("//tr[contains(concat(' ', normalize-space(@class), ' '), ' chuck-summary ')]");

            assertEquals(1, summaryRows.size(), "the build page should contain the Chuck Norris summary row");

            List<org.htmlunit.html.DomElement> factElements =
                    page.getByXPath("//tr[contains(concat(' ', normalize-space(@class), ' '), ' chuck-summary ')]"
                            + "//td[contains(concat(' ', normalize-space(@class), ' '), ' chuck-fact ')]/span");

            assertEquals(1, factElements.size(), "the summary row should contain one fact element");
            assertEquals(
                    FactGenerator.getFact(factIndex(), Locale.ENGLISH),
                    factElements.get(0).getTextContent().trim(),
                    "the expected fact should be rendered inside the summary row");

            assertFalse(
                    page.getByXPath(
                                    "//link[@rel='stylesheet' and contains(@href, '/plugin/chucknorris/css/chucknorris.css')]")
                            .isEmpty(),
                    "the Chuck Norris stylesheet should be linked");
        }
    }

    @Test
    void buildPageHidesImageWhenFactOnlyIsEnabled() throws Exception {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.get();
        config.setFactOnly(true);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(build);

            assertTrue(
                    page.getByXPath("//div[contains(concat(' ', normalize-space(@class), ' '), ' chuck-build-image ')]")
                            .isEmpty(),
                    "the build image container should not be rendered when Fact only is enabled");
        } finally {
            config.setFactOnly(false);
        }
    }

    @Test
    void buildPageHidesImageWhenShowImageIsFalse() throws Exception {
        RoundhouseAction action = build.getAction(RoundhouseAction.class);
        assertNotNull(action, "the build should have a RoundhouseAction");

        action.setShowImage(false);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(build);

            assertTrue(
                    page.getByXPath("//div[contains(concat(' ', normalize-space(@class), ' '), ' chuck-build-image ')]")
                            .isEmpty(),
                    "the build image container should not be rendered when showImage is false");
        }
    }

    private int factIndex() {
        return build.getAction(RoundhouseAction.class).getFactIndex();
    }
}
