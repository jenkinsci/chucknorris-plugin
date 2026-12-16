package hudson.plugins.chucknorris;

import static io.jenkins.plugins.casc.misc.Util.toYamlString;
import static org.junit.jupiter.api.Assertions.*;

import hudson.model.ListView;
import io.jenkins.plugins.casc.ConfigurationContext;
import io.jenkins.plugins.casc.ConfiguratorRegistry;
import io.jenkins.plugins.casc.impl.configurators.GlobalConfigurationCategoryConfigurator;
import io.jenkins.plugins.casc.misc.ConfiguredWithCode;
import io.jenkins.plugins.casc.misc.JenkinsConfiguredWithCodeRule;
import io.jenkins.plugins.casc.misc.junit.jupiter.WithJenkinsConfiguredWithCode;
import io.jenkins.plugins.casc.model.CNode;
import java.util.List;
import jenkins.appearance.AppearanceCategory;
import jenkins.model.GlobalConfigurationCategory;
import org.junit.jupiter.api.Test;

/**
 * The Chuck Norris settings set and exported through Configuration as Code.
 */
@WithJenkinsConfiguredWithCode
class ChuckNorrisConfigurationCascTest {

    @Test
    @ConfiguredWithCode("configuration-as-code-column.yml")
    void listViewColumnComesFromConfigurationAsCode(JenkinsConfiguredWithCodeRule j) {
        ListView view = (ListView) j.jenkins.getView("chuck");

        assertNotNull(view);
        assertTrue(view.getColumns().stream().anyMatch(ChuckNorrisColumn.class::isInstance));
    }

    @Test
    @ConfiguredWithCode("configuration-as-code.yml")
    void customFactsComeFromConfigurationAsCode(JenkinsConfiguredWithCodeRule j) {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.get();

        assertEquals(
                List.of("Chuck Norris reviews his own pull requests.", "Chuck Norris's builds are never flaky."),
                config.getCustomFactList());
        assertTrue(config.isCustomFactsOnly());
    }

    @Test
    @ConfiguredWithCode("configuration-as-code-global-settings.yml")
    void globalSettingsComeFromConfigurationAsCode(JenkinsConfiguredWithCodeRule j) {
        ChuckNorrisConfiguration config = ChuckNorrisConfiguration.get();

        assertTrue(config.isEnableForAllJobs());
        assertEquals(ImageSize.LARGE, config.getImageSize());
        assertTrue(config.isFactOnly());
    }

    @Test
    @ConfiguredWithCode("configuration-as-code-global-settings.yml")
    void globalSettingsAreExported(JenkinsConfiguredWithCodeRule j) throws Exception {
        String exported = toYamlString(exportChuckNorris());

        assertTrue(exported.contains("enableForAllJobs: true"), exported);
        assertTrue(exported.contains("imageSize: LARGE"), exported);
        assertTrue(exported.contains("factOnly: true"), exported);
    }

    private static CNode exportChuckNorris() throws Exception {
        ConfigurationContext context = new ConfigurationContext(ConfiguratorRegistry.get());
        GlobalConfigurationCategoryConfigurator appearance =
                new GlobalConfigurationCategoryConfigurator(GlobalConfigurationCategory.get(AppearanceCategory.class));
        CNode chuckNorris = appearance
                .describe(appearance.getTargetComponent(context), context)
                .asMapping()
                .get("chuckNorris");
        assertNotNull(chuckNorris, "the appearance section should have chuckNorris");
        return chuckNorris;
    }
}
