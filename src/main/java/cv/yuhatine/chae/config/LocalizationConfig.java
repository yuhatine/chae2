package cv.yuhatine.chae.config;

import com.vaadin.flow.i18n.I18NProvider;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import cv.yuhatine.chae.ui.support.ChaeI18nProvider;
import cv.yuhatine.chae.ui.support.UiIndexHtmlListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the Chae message bundles with Vaadin. */
@Configuration
public class LocalizationConfig {

    @Bean
    public I18NProvider i18nProvider() {
        return new ChaeI18nProvider();
    }

    @Bean
    public VaadinServiceInitListener indexHtmlLocaleListener() {
        return (ServiceInitEvent event) ->
                event.addIndexHtmlRequestListener(new UiIndexHtmlListener());
    }
}
