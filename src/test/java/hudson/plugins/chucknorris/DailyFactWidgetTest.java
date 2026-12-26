package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.ListView;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

class DailyFactWidgetTest {
    @Test
    @WithJenkins
    void onlyShowsTheFactWhenEnabledInEditView(JenkinsRule j) throws Exception {
        ListView view = new ListView("daily", j.jenkins);
        j.jenkins.addView(view);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertTrue(wc.getPage(view).querySelectorAll(".chuck-daily-fact").isEmpty());
            toggle(wc, view, j);
            HtmlPage page = wc.getPage(view);
            assertEquals(
                    1,
                    page.querySelectorAll(".pane-frame .pane-content .chuck-daily-fact")
                            .size());
            String fact = page.querySelector(".chuck-daily-fact td").asNormalizedText();
            assertFalse(fact.isBlank());
            assertEquals(
                    fact, wc.getPage(view).querySelector(".chuck-daily-fact td").asNormalizedText());
            toggle(wc, view, j);
            assertTrue(wc.getPage(view).querySelectorAll(".chuck-daily-fact").isEmpty());
        }
    }

    private static void toggle(JenkinsRule.WebClient wc, ListView view, JenkinsRule j) throws Exception {
        HtmlForm form = wc.goTo(view.getUrl() + "configure").getFormByName("viewConfig");
        String name = new DailyFactProperty().getDescriptor().getJsonSafeClassName();
        form.getInputByName(name).click();
        j.submit(form);
    }
}
