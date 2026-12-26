package hudson.plugins.chucknorris;

import hudson.Extension;
import hudson.model.ListView;
import hudson.model.View;
import hudson.model.ViewProperty;
import hudson.model.ViewPropertyDescriptor;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;

public final class DailyFactProperty extends ViewProperty {

    @DataBoundConstructor
    public DailyFactProperty() {}

    @Extension
    @Symbol("chuckNorrisDailyFact")
    public static final class DescriptorImpl extends ViewPropertyDescriptor {

        @Override
        public boolean isEnabledFor(View view) {
            return view instanceof ListView;
        }

        @Override
        public String getDisplayName() {
            return Messages.DailyFactWidget_Title();
        }
    }
}
