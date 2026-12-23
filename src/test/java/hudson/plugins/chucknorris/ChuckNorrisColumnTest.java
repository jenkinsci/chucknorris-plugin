package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.ListView;
import hudson.model.Result;
import hudson.views.ListViewColumn;
import java.util.List;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTableCell;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.FailureBuilder;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * The Chuck Norris list view column (#300): a small picture of Chuck's mood per job, with the fact as its tooltip.
 */
@WithJenkins
class ChuckNorrisColumnTest {

    private JenkinsRule j;
    private ListView view;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        view = new ListView("chuck", j.jenkins);
        view.setIncludeRegex(".*");
        view.getColumns().add(new ChuckNorrisColumn());
        j.jenkins.addView(view);
    }

    @Test
    void showsTheMoodOfEachJobsLastCompletedBuildWithItsFact() throws Exception {
        FreeStyleProject green = chuckProject("green");
        FreeStyleBuild greenBuild = j.buildAndAssertSuccess(green);
        FreeStyleProject red = chuckProject("red");
        red.getBuildersList().add(new FailureBuilder());
        FreeStyleBuild redBuild = j.assertBuildStatus(Result.FAILURE, red.scheduleBuild2(0));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(view);
            assertMood(page, "green", Style.THUMB_UP, greenBuild.getAction(RoundhouseAction.class));
            assertMood(page, "red", Style.BAD_ASS, redBuild.getAction(RoundhouseAction.class));
        }
    }

    @Test
    void followsTheLatestCompletedBuild() throws Exception {
        FreeStyleProject p = chuckProject("p");
        j.buildAndAssertSuccess(p);
        p.getBuildersList().add(new FailureBuilder());
        FreeStyleBuild latest = j.assertBuildStatus(Result.FAILURE, p.scheduleBuild2(0));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertMood(wc.getPage(view), "p", Style.BAD_ASS, latest.getAction(RoundhouseAction.class));
        }
    }

    @Test
    void leavesTheCellEmptyWithoutAFact() throws Exception {
        j.createFreeStyleProject("never-built");
        FreeStyleProject plain = j.createFreeStyleProject("no-chuck");
        j.buildAndAssertSuccess(plain);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(view);
            assertEquals(
                    0,
                    page.getByXPath("//img[contains(@class, 'chuck-column-image')]")
                            .size());
            assertTrue(cell(page, "never-built").asNormalizedText().isEmpty());
            assertTrue(cell(page, "no-chuck").asNormalizedText().isEmpty());
        }
    }

    @Test
    void isNotInNewViewsAndSurvivesSavingTheView() throws Exception {
        assertFalse(
                ListViewColumn.createDefaultInitialColumnList(ListView.class).stream()
                        .anyMatch(ChuckNorrisColumn.class::isInstance),
                "new views should not get the column until someone adds it");

        j.configRoundtrip(view);
        assertEquals(
                1,
                view.getColumns().stream()
                        .filter(ChuckNorrisColumn.class::isInstance)
                        .count());
    }

    private FreeStyleProject chuckProject(String name) throws Exception {
        FreeStyleProject p = j.createFreeStyleProject(name);
        p.getPublishersList().add(new CordellWalkerRecorder());
        return p;
    }

    private static void assertMood(HtmlPage page, String job, Style style, RoundhouseAction action) {
        HtmlTableCell cell = cell(page, job);
        List<HtmlImage> images = cell.getByXPath(".//img[contains(@class, 'chuck-column-image')]");
        assertEquals(1, images.size(), job + " should show one picture");
        HtmlImage image = images.get(0);
        assertTrue(image.getSrcAttribute().endsWith("/plugin/chucknorris/images/" + style.getImageFile()), job);
        assertTrue(image.getAttribute("class").contains(style.getCssClass()), job);
        assertEquals(action.getFact(), image.getAttribute("tooltip"), job + " should show its build's fact on hover");
        assertEquals(action.getFact(), image.getAttribute("alt"), job + " should expose its fact to screen readers");
        assertEquals(String.valueOf(style.ordinal()), cell.getAttribute("data"), job + " should sort by mood");
    }

    /** The Chuck Norris cell of a job's row, found from the column's position in the header. */
    private static HtmlTableCell cell(HtmlPage page, String job) {
        List<HtmlTableCell> headers = page.getByXPath("//table[@id='projectstatus']//thead//th");
        int index = -1;
        for (int i = 0; i < headers.size(); i++) {
            if (headers.get(i).asNormalizedText().trim().startsWith("Chuck")) {
                assertEquals("col", headers.get(i).getAttribute("scope"));
                index = i;
            }
        }
        assertTrue(index >= 0, "the view should have a Chuck column");
        Object row = page.getFirstByXPath("//table[@id='projectstatus']//tr[@id='job_" + job + "']");
        List<HtmlTableCell> cells = ((org.htmlunit.html.HtmlTableRow) row).getCells();
        return assertInstanceOf(HtmlTableCell.class, cells.get(index));
    }
}
