package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cloudbees.hudson.plugins.folder.Folder;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class FolderFactsTest {

    private JenkinsRule j;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        j = rule;
        ChuckNorrisConfiguration.get().setCustomFacts("global");
    }

    @Test
    void factsAreAddedFromTheNearestFolderUp() throws Exception {
        Folder parent = folder(j.jenkins.createProject(Folder.class, "parent"), "from parent", false);
        Folder child = folder(parent.createProject(Folder.class, "child"), "from child", false);

        CustomFacts facts = factsFor(build(child));

        assertEquals(List.of("from child", "from parent", "global"), facts.facts());
        assertFalse(facts.only());
    }

    @Test
    void aFolderWithOnlyItsFactsIgnoresWhatIsAboveIt() throws Exception {
        Folder parent = folder(j.jenkins.createProject(Folder.class, "parent"), "from parent", false);
        Folder child = folder(parent.createProject(Folder.class, "child"), "from child", true);

        FreeStyleBuild build = build(child);

        assertEquals("from child", build.getAction(RoundhouseAction.class).getFact());
        assertEquals(new CustomFacts(List.of("from child"), true), factsFor(build));
    }

    @Test
    void aFolderWithoutFactsChangesNothing() throws Exception {
        Folder folder = folder(j.jenkins.createProject(Folder.class, "empty"), "", true);

        assertEquals(new CustomFacts(List.of("global"), false), factsFor(build(folder)));
    }

    @Test
    void theFolderFormKeepsTheSettings() throws Exception {
        Folder folder = folder(j.jenkins.createProject(Folder.class, "f"), "one\ntwo", true);

        j.configRoundtrip(folder);

        ChuckNorrisFolderProperty property = folder.getProperties().get(ChuckNorrisFolderProperty.class);
        assertEquals("one\ntwo", property.getCustomFacts());
        assertTrue(property.isCustomFactsOnly());
    }

    @Test
    void markupInAFolderFactIsShownAsText() throws Exception {
        String markup = "<img src=x id=injected>";
        Folder folder = folder(j.jenkins.createProject(Folder.class, "f"), markup, true);
        FreeStyleBuild build = build(folder);

        try (JenkinsRule.WebClient client = j.createWebClient()) {
            String page = client.getPage(build).getWebResponse().getContentAsString();

            assertFalse(page.contains(markup), "the fact was not escaped");
            assertTrue(page.contains("&lt;img src=x id=injected"), "the fact is not on the page");
        }
    }

    private static Folder folder(Folder folder, String facts, boolean only) throws IOException {
        ChuckNorrisFolderProperty property = new ChuckNorrisFolderProperty();
        property.setCustomFacts(facts);
        property.setCustomFactsOnly(only);
        folder.addProperty(property);
        return folder;
    }

    private FreeStyleBuild build(Folder folder) throws Exception {
        FreeStyleProject project = folder.createProject(FreeStyleProject.class, "p");
        project.getPublishersList().add(new CordellWalkerRecorder());
        return j.buildAndAssertSuccess(project);
    }

    private static CustomFacts factsFor(FreeStyleBuild build) {
        return CustomFacts.of(build, ChuckNorrisConfiguration.get());
    }
}
