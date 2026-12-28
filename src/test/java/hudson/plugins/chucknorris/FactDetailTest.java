package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Locale;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Renders a build's Changes page, which has the same details bar as Pipeline Graph View and no {@code summary.jelly}.
 */
@WithJenkins
class FactDetailTest {

    private static final String ITEM =
            "//div[@class='jenkins-details']/div[@class='jenkins-details__item'][.//img[contains(@src, '/plugin/chucknorris/')]]";

    @Test
    void detailsBarShowsFactAndMoodInTheViewersLanguage(JenkinsRule j) throws Exception {
        WorkflowRun build = build(j, "chuckNorris()");
        int factIndex = build.getAction(RoundhouseAction.class).getFactIndex();

        List<DomElement> items = details(j, build);

        assertEquals(1, items.size());
        assertEquals(
                FactGenerator.getFact(factIndex, Locale.GERMAN),
                items.get(0).getTextContent().trim());
        assertEquals("Chuck ist zufrieden", items.get(0).getAttribute("tooltip"));
    }

    @Test
    void detailsBarEscapesCustomFacts(JenkinsRule j) throws Exception {
        WorkflowRun build = build(j, "");
        build.addAction(new RoundhouseAction(Style.THUMB_UP, "<b>Chuck</b> & co"));

        List<DomElement> items = details(j, build);

        assertEquals(1, items.size());
        assertEquals("<b>Chuck</b> & co", items.get(0).getTextContent().trim());
    }

    @Test
    void detailsBarHasNoFactForABuildWithoutChuck(JenkinsRule j) throws Exception {
        assertEquals(List.of(), details(j, build(j, "")));
    }

    private static WorkflowRun build(JenkinsRule j, String script) throws Exception {
        WorkflowJob job = j.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition(script, true));
        return j.buildAndAssertSuccess(job);
    }

    private static List<DomElement> details(JenkinsRule j, WorkflowRun build) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.addRequestHeader("Accept-Language", "de");
            HtmlPage page = wc.getPage(build, "changes");
            assertFalse(page.getByXPath("//div[@class='jenkins-details']").isEmpty(), "page has no details bar");
            return page.getByXPath(ITEM);
        }
    }
}
