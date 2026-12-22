package hudson.plugins.chucknorris;

import hudson.EnvVars;
import hudson.Extension;
import hudson.model.EnvironmentContributor;
import hudson.model.Run;
import hudson.model.TaskListener;
import java.util.Locale;

@Extension
public final class ChuckNorrisEnvironmentContributor extends EnvironmentContributor {

    @Override
    public void buildEnvironmentFor(Run run, EnvVars env, TaskListener listener) {
        RoundhouseAction action = run.getAction(RoundhouseAction.class);
        if (action == null) {
            return;
        }

        Integer index = action.getFactIndex();
        String fact = index == null ? action.getFact() : FactGenerator.getFact(index, Locale.getDefault());

        env.put("CHUCK_NORRIS_FACT", fact);
        env.put("CHUCK_NORRIS_MOOD", action.getStyle().name());
    }
}
