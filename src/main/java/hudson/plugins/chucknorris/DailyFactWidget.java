package hudson.plugins.chucknorris;

import hudson.Extension;
import hudson.model.ListView;
import hudson.widgets.Widget;
import java.time.LocalDate;
import java.util.List;
import jenkins.widgets.WidgetFactory;
import org.jvnet.localizer.LocaleProvider;

/** One localized fact for the controller's current calendar day. */
public final class DailyFactWidget extends Widget {
    public String getTitle() {
        return Messages.DailyFactWidget_Title();
    }

    public String getFact() {
        return FactGenerator.dailyFact(LocalDate.now(), LocaleProvider.getLocale());
    }

    @Extension
    public static final class Factory extends WidgetFactory<ListView, DailyFactWidget> {
        @Override
        public Class<ListView> type() {
            return ListView.class;
        }

        @Override
        public Class<DailyFactWidget> widgetType() {
            return DailyFactWidget.class;
        }

        @Override
        public List<DailyFactWidget> createFor(ListView view) {
            return view.getProperties().get(DailyFactProperty.class) == null
                    ? List.of()
                    : List.of(new DailyFactWidget());
        }
    }
}
