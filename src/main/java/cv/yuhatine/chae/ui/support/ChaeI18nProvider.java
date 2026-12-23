package cv.yuhatine.chae.ui.support;

import com.vaadin.flow.i18n.I18NProvider;
import java.util.List;
import java.util.Locale;

/** Bridges Vaadin's translation lookup to the original Chae message bundles. */
public class ChaeI18nProvider implements I18NProvider {

    @Override
    public List<Locale> getProvidedLocales() {
        return Locales.TAGS.stream().map(Locales::toLocale).toList();
    }

    @Override
    public String getTranslation(String key, Locale locale, Object... params) {
        if (key == null) {
            return "";
        }
        String translated = Messages.get().format(locale, key, params);
        if (translated.equals(key) && key.startsWith("vaadin.")) {
            return key.substring("vaadin.".length());
        }
        return translated;
    }
}
