package cv.yuhatine.chae.ui;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.Location;
import cv.yuhatine.chae.ui.components.ErrorPanel;
import cv.yuhatine.chae.ui.components.StorageSync;
import cv.yuhatine.chae.ui.state.LibraryRecord;
import cv.yuhatine.chae.ui.state.LibraryRefresher;
import cv.yuhatine.chae.ui.state.Preferences;
import cv.yuhatine.chae.ui.state.UiState;
import cv.yuhatine.chae.ui.support.BrowserStore;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Locales;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Shared shell for every Chae view: header navigation, offline banner, footer,
 * browser-storage synchronization and the style/theme controls. Subclasses
 * provide the route content.
 */
public abstract class MainLayout extends VerticalLayout implements AfterNavigationObserver {

    private static final String[] THEME_SEQUENCE = {"light", "dark", "system"};

    private final Div headerHost = new Div();
    private final Main main = new Main();
    private final Div footerHost = new Div();
    private final Span offlineBanner = new Span();
    private final StorageSync storageSync = new StorageSync();
    private Runnable stateListener;
    private boolean storageStarted;
    private String renderedLocation;

    protected MainLayout() {
        setPadding(false);
        setSpacing(false);
        setSizeFull();
        addClassName("chae-shell");
        main.setId("main");
        main.addClassName("chae-main");

        Anchor skip = new Anchor("#main", Ui.tr("common.skipToContent"));
        skip.addClassName("skip-link");
        add(skip);

        offlineBanner.setId("chae-offline-banner");
        offlineBanner.addClassNames("offline-bar", "container-content");
        offlineBanner.getElement().setAttribute("role", "status");
        offlineBanner.setText(Ui.tr("common.offline") + " · " + Ui.tr("common.localOnly"));
        offlineBanner.getElement().setAttribute("hidden", true);

        add(offlineBanner, headerHost, main, footerHost, storageSync);
    }

    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        String sessionLocale = Locales.sessionLocale();
        if (sessionLocale != null && UI.getCurrent() != null) {
            UI.getCurrent().setLocale(Locales.toLocale(sessionLocale));
        }
        UiState state = UiState.get();
        stateListener = () -> {
            UI ui = UI.getCurrent();
            if (ui == null) {
                return;
            }
            ui.access(this::renderAll);
        };
        state.addListener(stateListener);
        BrowserStore.setupOfflineBanner();
        renderedLocation = currentLocation();
        renderAll();
        if (!state.isLoaded()) {
            if (!storageStarted) {
                storageStarted = true;
                storageSync.start();
            }
        } else {
            state.applyDocumentPreferences();
        }
    }

    @Override
    protected void onDetach(DetachEvent event) {
        UiState state = UiState.get();
        if (stateListener != null) {
            state.removeListener(stateListener);
        }
        super.onDetach(event);
    }

    /**
     * Vaadin reuses the view instance when only route or query parameters
     * change (for example search pagination {@code ?page=2} to
     * {@code ?page=3}, popular period tabs, or the next reader chapter), so
     * {@code onAttach} does not run again. Rebuild the content whenever the
     * location actually changed; the initial navigation is already rendered
     * from {@code onAttach} and is skipped here.
     */
    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String location = event.getLocation().getPathWithQueryParameters();
        if (location.equals(renderedLocation) || getUI().isEmpty()) {
            return;
        }
        renderedLocation = location;
        renderAll();
    }

    private String currentLocation() {
        UI ui = UI.getCurrent();
        if (ui == null) {
            return null;
        }
        Location location = ui.getInternals().getActiveViewLocation();
        return location == null ? null : location.getPathWithQueryParameters();
    }

    /** Rebuilds the shell and the route content. */
    public void refreshAll() {
        if (getUI().isEmpty()) {
            return;
        }
        renderAll();
    }

    private void renderAll() {
        UiState state = UiState.get();
        if (state.isLoaded()) {
            state.applyDocumentPreferences();
            BrowserStore.setupOfflineBanner();
            maybeAutoRefresh(state);
        }
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().setTitle(Ui.tr("common.appName"));
            ui.getPage().executeJs("document.documentElement.lang = $0", Locales.currentTag());
        }
        renderHeader();
        renderMain();
        renderFooter();
    }

    private void renderHeader() {
        UiState state = UiState.get();
        headerHost.removeAll();
        Div header = Dom.div("site-header");
        Div inner = Dom.div("container-content", "header-inner");
        Anchor brand = new Anchor("/");
        brand.addClassName("brand");
        Image logo = new Image("/chae/logo.svg", "");
        logo.addClassName("brand-logo");
        logo.getElement().setAttribute("aria-hidden", "true");
        logo.setWidth("28px");
        logo.setHeight("28px");
        brand.add(logo, new Span(Ui.tr("common.appName") + "."));
        brand.getElement().setAttribute("aria-label",
                Ui.tr("common.appName") + ": " + Ui.tr("common.tagline"));
        inner.add(brand);

        Div nav = Dom.div("primary-nav");
        nav.getElement().setAttribute("aria-label", Ui.tr("nav.primary"));
        for (String[] item : navItems()) {
            Anchor link = new Anchor(item[1], Ui.tr(item[0]));
            link.addClassName("nav-link");
            if (isActive(item[1])) {
                link.getElement().setAttribute("aria-current", "page");
            }
            nav.add(link);
        }
        inner.add(nav);

        Div actions = Dom.div("header-actions");
        actions.add(themeButton(state));
        actions.add(localeSelect(false));
        Button menu = new Button(Ui.tr("common.menu"), event -> openMobileMenu(state));
        menu.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        menu.addClassName("mobile-menu-button");
        actions.add(menu);
        inner.add(actions);
        header.add(inner);
        headerHost.add(header);
    }

    private void renderMain() {
        main.removeAll();
        UiState state = UiState.get();
        if (!state.isLoaded()) {
            Div loading = Dom.div("container-content", "chae-loading");
            loading.getElement().setAttribute("aria-busy", "true");
            loading.add(Dom.p(Ui.tr("common.loading"), "chae-muted"));
            main.add(loading);
            return;
        }
        try {
            Component content = buildContent();
            if (content != null) {
                main.add(content);
            }
        } catch (RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(MainLayout.class)
                    .warn("view failed type={} message={}", ex.getClass().getSimpleName(),
                            ex.getMessage() == null ? "" : ex.getMessage().replaceAll("[\\r\\n]", " "));
            main.add(new ErrorPanel(ex, this::refreshAll));
        }
    }

    private void renderFooter() {
        footerHost.removeAll();
        Div footer = Dom.div("site-footer");
        Div inner = Dom.div("container-content", "footer-inner");
        inner.add(Dom.p(Ui.tr("library.storageLocal"), "chae-muted"));
        inner.add(Dom.a("/settings", Ui.tr("settings.title"), "chae-text-link"));
        footer.add(inner);
        footerHost.add(footer);
    }

    private Button themeButton(UiState state) {
        String theme = state.preferences().theme();
        String label = switch (theme) {
            case "light" -> Ui.tr("common.themeLight");
            case "dark" -> Ui.tr("common.themeDark");
            default -> Ui.tr("common.themeSystem");
        };
        Button button = new Button(Ui.tr("common.theme") + ": " + label);
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.addClassName("theme-toggle");
        button.getElement().setAttribute("aria-label", Ui.tr("common.theme") + ": " + label);
        button.addClickListener(event -> {
            int index = indexOf(THEME_SEQUENCE, state.preferences().theme());
            String next = THEME_SEQUENCE[(index + 1) % THEME_SEQUENCE.length];
            state.setPreferences(state.preferences().withTheme(next));
        });
        return button;
    }

    private static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    private Select<String> localeSelect(boolean withLabel) {
        Select<String> select = new Select<>();
        select.setItems(Locales.TAGS);
        select.setItemLabelGenerator(Locales.NAMES::get);
        select.setValue(Locales.currentTag());
        select.addClassName("locale-select");
        select.getElement().setAttribute("aria-label", Ui.tr("common.language"));
        if (withLabel) {
            select.setLabel(Ui.tr("common.language"));
        }
        select.addValueChangeListener(event -> {
            if (event.getValue() == null || event.getValue().equals(Locales.currentTag())) {
                return;
            }
            Locales.set(event.getValue());
            UI ui = UI.getCurrent();
            if (ui != null) {
                ui.getPage().reload();
            }
        });
        return select;
    }

    private void openMobileMenu(UiState state) {
        Dialog dialog = new Dialog();
        dialog.addClassName("mobile-menu-dialog");
        dialog.setHeaderTitle(Ui.tr("common.appName"));
        dialog.add(Dom.p(Ui.tr("common.tagline"), "chae-muted"));
        Div nav = Dom.div("mobile-nav");
        for (String[] item : navItems()) {
            Anchor link = new Anchor(item[1], Ui.tr(item[0]));
            link.addClassName("nav-link");
            if (isActive(item[1])) {
                link.getElement().setAttribute("aria-current", "page");
            }
            nav.add(link);
        }
        dialog.add(nav);
        dialog.add(localeSelect(true));

        Checkbox dataSaver = new Checkbox(Ui.tr("common.dataSaver"), state.preferences().dataSaver());
        dataSaver.addValueChangeListener(event -> state.setPreferences(
                state.preferences().withDataSaver(Boolean.TRUE.equals(event.getValue()))));
        Checkbox reducedMotion = new Checkbox(Ui.tr("settings.reducedMotion"),
                "always".equals(state.preferences().reducedMotion()));
        reducedMotion.addValueChangeListener(event -> state.setPreferences(
                state.preferences().withReducedMotion(Boolean.TRUE.equals(event.getValue())
                        ? "always" : "system")));
        dialog.add(dataSaver, reducedMotion);

        Button close = new Button(Ui.tr("common.close"), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private List<String[]> navItems() {
        return List.of(
                new String[]{"nav.discover", "/"},
                new String[]{"nav.search", "/search"},
                new String[]{"nav.library", "/library"},
                new String[]{"nav.settings", "/settings"});
    }

    private boolean isActive(String href) {
        UI ui = UI.getCurrent();
        if (ui == null || ui.getInternals().getActiveViewLocation() == null) {
            return false;
        }
        String path = "/" + ui.getInternals().getActiveViewLocation().getPath();
        if (path.equals("//")) {
            path = "/";
        }
        return href.equals("/") ? path.equals("/") : path.equals(href) || path.startsWith(href + "/");
    }

    private void maybeAutoRefresh(UiState state) {
        Preferences prefs = state.preferences();
        if (state.isAutoRefreshChecked() || !prefs.libraryAutoRefresh() || state.library().isEmpty()) {
            return;
        }
        state.markAutoRefreshChecked();
        long intervalMs = prefs.refreshIntervalMinutes() * 60_000L;
        if (state.lastRefresh() > 0 && System.currentTimeMillis() - state.lastRefresh() < intervalMs) {
            return;
        }
        LibraryRefresher refresher = Ui.bean(LibraryRefresher.class);
        UI ui = UI.getCurrent();
        if (refresher == null || ui == null) {
            return;
        }
        List<LibraryRecord> snapshot = new ArrayList<>(state.library().values());
        CompletableFuture.supplyAsync(() -> refresher.refresh(snapshot))
                .thenAccept(result -> ui.access(() -> state.applyRefreshResult(result)));
    }

    /** Sets the browser tab title and keeps social meta in sync with the route. */
    protected void setPageTitle(String title) {
        UI ui = UI.getCurrent();
        if (ui != null) {
            String fullTitle = title == null || title.isEmpty()
                    ? Ui.tr("common.appName") : title + " \u00b7 " + Ui.tr("common.appName");
            ui.getPage().setTitle(fullTitle);
            ui.getPage().executeJs("""
                    const setMeta = (selector, attr, value) => {
                      const el = document.head.querySelector(selector);
                      if (el) el.setAttribute(attr, value);
                    };
                    setMeta('meta[property="og:title"]', 'content', $0);
                    setMeta('meta[name="twitter:title"]', 'content', $0);
                    setMeta('meta[property="og:url"]', 'content',
                      'https://chae.yuhatine.cv' + window.location.pathname);
                    setMeta('link[rel="canonical"]', 'href',
                      'https://chae.yuhatine.cv' + window.location.pathname);
                    """, fullTitle);
        }
    }

    /** Route content supplied by each view. */
    protected abstract Component buildContent();
}
