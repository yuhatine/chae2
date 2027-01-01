package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.slider.IntegerSlider;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.state.LibraryRefresher;
import cv.yuhatine.chae.ui.state.Preferences;
import cv.yuhatine.chae.ui.state.UiState;
import cv.yuhatine.chae.ui.support.BrowserStore;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Locales;
import cv.yuhatine.chae.ui.support.Ui;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** All Chae preferences: appearance, language, reader, data, library, accessibility, privacy. */
@Route("settings")
public class SettingsView extends MainLayout {

    private final List<String[]> sections = List.of(
            new String[]{"appearance", "settings.appearance", "settings.appearanceDescription"},
            new String[]{"language", "settings.language", "settings.languageDescription"},
            new String[]{"reader", "settings.reader", "settings.readerDescription"},
            new String[]{"images-data", "settings.imagesData", "settings.imagesDataDescription"},
            new String[]{"library", "settings.library", "settings.libraryDescription"},
            new String[]{"accessibility", "settings.accessibility", "settings.accessibilityDescription"},
            new String[]{"privacy", "settings.privacy", "settings.privacyDescription"});

    private Span clearedNotice;

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("settings.title"));
        UiState state = UiState.get();
        Div container = Dom.div("container-content", "chae-page", "settings-page");
        container.add(new PageHeader(Ui.tr("settings.title"), Ui.tr("settings.description")));
        Div saveStatus = Dom.div("settings-save-status");
        saveStatus.add(Dom.span("", "settings-save-dot"));
        saveStatus.add(Dom.span(Ui.tr("settings.saveStatus")));
        container.add(saveStatus);

        Div layout = Dom.div("settings-layout");
        Div nav = Dom.div("settings-nav");
        for (String[] section : sections) {
            nav.add(new Anchor("#setting-" + section[0], Ui.tr(section[1])));
        }
        layout.add(nav);

        Div content = Dom.div("settings-content");
        content.add(section("appearance", appearanceSection(state)));
        content.add(section("language", languageSection()));
        content.add(section("reader", readerSection(state)));
        content.add(section("images-data", dataSection(state)));
        content.add(section("library", librarySection(state)));
        content.add(section("accessibility", accessibilitySection(state)));
        content.add(section("privacy", privacySection(state)));
        layout.add(content);
        container.add(layout);
        return container;
    }

    private Component section(String id, Component body) {
        String[] meta = sections.stream().filter(item -> item[0].equals(id)).findFirst().orElse(null);
        Div section = Dom.div("settings-section");
        section.setId("setting-" + id);
        Div head = Dom.div("settings-section-head");
        head.add(Dom.h2(Ui.tr(meta[1]), "chae-section-title"));
        head.add(Dom.p(Ui.tr(meta[2]), "chae-muted"));
        section.add(head);
        section.add(body);
        return section;
    }

    private Component appearanceSection(UiState state) {
        Preferences prefs = state.preferences();
        Div host = Dom.div("settings-rows");

        Div styleBlock = Dom.div("style-options");
        List<Div> styleCards = new ArrayList<>();
        List<Span> styleBadges = new ArrayList<>();
        for (String value : List.of("monochrome", "neobrutalism")) {
            Div option = Dom.div("style-option");
            boolean selected = value.equals(prefs.visualStyle());
            option.getElement().setAttribute("data-selected", Boolean.toString(selected));
            option.getElement().setAttribute("role", "button");
            option.getElement().setAttribute("tabindex", "0");
            option.getElement().setAttribute("aria-pressed", Boolean.toString(selected));
            option.getElement().setAttribute("aria-label", Ui.tr("monochrome".equals(value)
                    ? "settings.styleMonochrome" : "settings.styleNeobrutalism"));
            Div optionHead = Dom.div("style-option-head");
            optionHead.add(Dom.span(Ui.tr("monochrome".equals(value)
                    ? "settings.styleMonochrome" : "settings.styleNeobrutalism"), "style-option-title"));
            Span badge = Dom.span(Ui.tr("settings.styleSelected"), "style-option-badge");
            badge.setVisible(selected);
            optionHead.add(badge);
            option.add(optionHead);
            option.add(Dom.p(Ui.tr("monochrome".equals(value)
                    ? "settings.styleMonochromeDescription" : "settings.styleNeobrutalismDescription"),
                    "chae-meta"));
            option.addClickListener(event -> {
                UiState.get().setPreferences(UiState.get().preferences().withVisualStyle(value));
                for (int i = 0; i < styleCards.size(); i++) {
                    boolean now = List.of("monochrome", "neobrutalism").get(i).equals(value);
                    styleCards.get(i).getElement().setAttribute("data-selected", Boolean.toString(now));
                    styleCards.get(i).getElement().setAttribute("aria-pressed", Boolean.toString(now));
                    styleBadges.get(i).setVisible(now);
                }
            });
            styleCards.add(option);
            styleBadges.add(badge);
            styleBlock.add(option);
        }
        host.add(settingRow(Ui.tr("settings.visualStyle"),
                Ui.tr("settings.visualStyleDescription"), styleBlock));

        Map<String, String> themes = new LinkedHashMap<>();
        themes.put("system", Ui.tr("common.themeSystem"));
        themes.put("light", Ui.tr("common.themeLight"));
        themes.put("dark", Ui.tr("common.themeDark"));
        host.add(settingRow(Ui.tr("settings.theme"), Ui.tr("settings.themeDescription"),
                select(themes, prefs.theme(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withTheme(value)))));

        Map<String, String> surfaces = new LinkedHashMap<>();
        surfaces.put("paper", Ui.tr("settings.paper"));
        surfaces.put("ink", Ui.tr("settings.ink"));
        host.add(settingRow(Ui.tr("settings.readingSurface"),
                Ui.tr("settings.readingSurfaceDescription"),
                select(surfaces, prefs.surface(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withSurface(value)))));

        Map<String, String> scales = new LinkedHashMap<>();
        scales.put("100", "100%");
        scales.put("112.5", "112.5%");
        scales.put("125", "125%");
        String currentScale = prefs.textScale() == Math.rint(prefs.textScale())
                ? Integer.toString((int) prefs.textScale()) : Double.toString(prefs.textScale());
        host.add(settingRow(Ui.tr("settings.typographyScale"),
                Ui.tr("settings.typographyScaleDescription"),
                select(scales, currentScale, value -> UiState.get().setPreferences(
                        UiState.get().preferences().withTextScale(Double.parseDouble(value))))));
        return host;
    }

    private Component languageSection() {
        Map<String, String> locales = new LinkedHashMap<>();
        for (String tag : Locales.TAGS) {
            locales.put(tag, Locales.NAMES.get(tag));
        }
        Select<String> select = select(locales, Locales.currentTag(), value -> {
            Locales.set(value);
            UI ui = UI.getCurrent();
            if (ui != null) {
                ui.getPage().reload();
            }
        });
        select.setId("setting-language");
        return wrap(settingRow(Ui.tr("settings.interfaceLanguage"), null, select));
    }

    private Div wrap(Component component) {
        Div div = Dom.div("settings-rows");
        div.add(component);
        return div;
    }

    private Component readerSection(UiState state) {
        Preferences prefs = state.preferences();
        Div host = Dom.div("settings-rows");

        Map<String, String> layouts = new LinkedHashMap<>();
        layouts.put("vertical", Ui.tr("reader.vertical"));
        layouts.put("paged", Ui.tr("reader.paged"));
        host.add(settingRow(Ui.tr("settings.layout"), Ui.tr("settings.layoutDescription"),
                select(layouts, prefs.readerLayout(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withReaderLayout(value)))));

        Map<String, String> directions = new LinkedHashMap<>();
        directions.put("ltr", Ui.tr("reader.ltr"));
        directions.put("rtl", Ui.tr("reader.rtl"));
        host.add(settingRow(Ui.tr("settings.direction"), Ui.tr("settings.directionDescription"),
                select(directions, prefs.readerDirection(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withReaderDirection(value)))));

        Map<String, String> fits = new LinkedHashMap<>();
        fits.put("width", Ui.tr("reader.fitWidth"));
        fits.put("height", Ui.tr("reader.fitHeight"));
        host.add(settingRow(Ui.tr("settings.pageFit"), Ui.tr("settings.pageFitDescription"),
                select(fits, prefs.pageFit(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withPageFit(value)))));

        IntegerSlider speed = new IntegerSlider();
        speed.setMin(20);
        speed.setMax(240);
        speed.setStep(10);
        speed.setValue(prefs.autoScrollSpeed());
        speed.addClassName("settings-slider");
        Span speedValue = Dom.span(Ui.fmt("settings.speedValue",
                Map.of("count", prefs.autoScrollSpeed())), "settings-slider-value");
        speed.addValueChangeListener(event -> {
            Integer value = event.getValue();
            if (value != null) {
                speedValue.setText(Ui.fmt("settings.speedValue", Map.of("count", value)));
                UiState.get().setPreferences(UiState.get().preferences()
                        .withAutoScrollSpeed(value));
            }
        });
        Div speedWrap = Dom.div("settings-slider-wrap");
        speedWrap.add(speed, speedValue);
        host.add(settingRow(Ui.tr("settings.autoScrollSpeed"),
                Ui.tr("settings.autoScrollDescription"), speedWrap));

        host.add(settingRow(Ui.tr("settings.pinchZoom"),
                Ui.tr("settings.pinchZoomDescription"), checkbox(Ui.tr("settings.pinchZoom"), prefs.pinchZoom(), value ->
                        UiState.get().setPreferences(UiState.get().preferences()
                                .withPinchZoom(Boolean.TRUE.equals(value))))));

        Button shortcuts = new Button(Ui.tr("settings.keyboardHelp"), event -> openShortcutsDialog());
        shortcuts.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        shortcuts.addClassName("chae-button");
        host.add(settingRow(Ui.tr("settings.keyboardHelp"),
                Ui.tr("settings.keyboardHelpDescription"), shortcuts));
        return host;
    }

    private Component dataSection(UiState state) {
        Preferences prefs = state.preferences();
        Div host = Dom.div("settings-rows");
        Map<String, String> prefetch = new LinkedHashMap<>();
        prefetch.put("0", Ui.tr("settings.prefetchNone"));
        prefetch.put("1", Ui.tr("settings.prefetchOne"));
        prefetch.put("2", Ui.tr("settings.prefetchTwo"));
        prefetch.put("3", Ui.tr("settings.prefetchThree"));
        Select<String> prefetchSelect = select(prefetch,
                Integer.toString(prefs.dataSaver() ? 0 : prefs.prefetch()), value -> {
                        if (!UiState.get().preferences().dataSaver()) {
                            UiState.get().setPreferences(UiState.get().preferences()
                                    .withPrefetch(Integer.parseInt(value)));
                        }
                });
        prefetchSelect.setEnabled(!prefs.dataSaver());
        host.add(settingRow(Ui.tr("settings.dataSaver"),
                Ui.tr("settings.dataSaverDescription"), checkbox(Ui.tr("settings.dataSaver"), prefs.dataSaver(), value -> {
                        UiState.get().setPreferences(UiState.get().preferences()
                                .withDataSaver(Boolean.TRUE.equals(value)));
                        prefetchSelect.setEnabled(!Boolean.TRUE.equals(value));
                        if (Boolean.TRUE.equals(value)) {
                            prefetchSelect.setValue("0");
                        } else {
                            prefetchSelect.setValue(Integer.toString(
                                    UiState.get().preferences().prefetch()));
                        }
                })));
        host.add(settingRow(Ui.tr("settings.prefetch"),
                Ui.tr("settings.prefetchDescription"), prefetchSelect));
        return host;
    }

    private Component librarySection(UiState state) {
        Preferences prefs = state.preferences();
        Div host = Dom.div("settings-rows");
        host.add(settingRow(Ui.tr("settings.backgroundRefresh"),
                Ui.tr("settings.backgroundRefreshDescription"), checkbox(Ui.tr("settings.backgroundRefresh"), prefs.libraryAutoRefresh(),
                        value -> UiState.get().setPreferences(UiState.get().preferences()
                                .withLibraryAutoRefresh(Boolean.TRUE.equals(value))))));

        Map<String, String> intervals = new LinkedHashMap<>();
        intervals.put("15", Ui.fmt("settings.minutes", Map.of("count", 15)));
        intervals.put("30", Ui.fmt("settings.minutes", Map.of("count", 30)));
        intervals.put("60", Ui.tr("settings.oneHour"));
        intervals.put("180", Ui.tr("settings.threeHours"));
        host.add(settingRow(Ui.tr("settings.refreshInterval"),
                Ui.tr("settings.refreshIntervalDescription"),
                select(intervals, Integer.toString(prefs.refreshIntervalMinutes()), value ->
                        UiState.get().setPreferences(UiState.get().preferences()
                                .withRefreshIntervalMinutes(Integer.parseInt(value))))));

        Button refreshNow = new Button(Ui.tr("library.manualRefresh"), event -> {
            UiState current = UiState.get();
            LibraryRefresher refresher = Ui.bean(LibraryRefresher.class);
            if (refresher == null) {
                return;
            }
            LibraryRefresher.Result result = refresher.refresh(
                    new ArrayList<>(current.library().values()));
            current.applyRefreshResult(result);
        });
        refreshNow.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        refreshNow.addClassName("chae-button");
        Anchor openLibrary = new Anchor("/library", Ui.tr("settings.openLibrary"));
        openLibrary.addClassName("chae-text-link");
        Div actions = Dom.div("settings-inline-actions");
        actions.add(refreshNow, openLibrary);
        host.add(settingRow(Ui.tr("settings.manualRefresh"),
                Ui.tr("settings.manualRefreshDescription"), actions));
        return host;
    }

    private Component accessibilitySection(UiState state) {
        Preferences prefs = state.preferences();
        Div host = Dom.div("settings-rows");
        Map<String, String> motions = new LinkedHashMap<>();
        motions.put("system", Ui.tr("settings.system"));
        motions.put("always", Ui.tr("settings.always"));
        host.add(settingRow(Ui.tr("settings.reducedMotion"),
                Ui.tr("settings.reducedMotionDescription"),
                select(motions, prefs.reducedMotion(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withReducedMotion(value)))));

        Map<String, String> contrasts = new LinkedHashMap<>();
        contrasts.put("normal", Ui.tr("settings.contrastNormal"));
        contrasts.put("strong", Ui.tr("settings.contrastStrong"));
        host.add(settingRow(Ui.tr("settings.contrast"),
                Ui.tr("settings.contrastDescription"),
                select(contrasts, prefs.contrast(), value -> UiState.get().setPreferences(
                        UiState.get().preferences().withContrast(value)))));

        Span key = Dom.span("Tab", "kbd");
        host.add(settingRow(Ui.tr("settings.focusGuidance"),
                Ui.tr("settings.focusGuidanceDescription"), key));
        return host;
    }

    private Component privacySection(UiState state) {
        Div host = Dom.div("settings-rows");
        Span usage = Dom.span("", "storage-usage");
        usage.setId("chae-storage-usage");
        host.add(settingRow(Ui.tr("settings.storageUsage"),
                Ui.tr("settings.storageUsageDescription"), usage));
        BrowserStore.showStorageUsage(usage.getElement(), Ui.tr("settings.storageUnavailable"));

        Button clearData = new Button(Ui.tr("settings.clearData"), event -> confirmClearData());
        clearData.addClassName("chae-button");
        Div clearRow = settingRow(Ui.tr("settings.clearData"),
                Ui.tr("settings.clearDataDescription"), clearData);
        clearRow.addClassName("setting-row-danger");
        host.add(clearRow);

        Button clearCache = new Button(Ui.tr("settings.clearCache"), event -> {
            UI ui = UI.getCurrent();
            if (ui != null) {
                ui.getPage().executeJs("window.sessionStorage && window.sessionStorage.clear()");
            }
            if (clearedNotice != null) {
                clearedNotice.setText(Ui.tr("settings.cacheCleared"));
                clearedNotice.setVisible(true);
            }
        });
        clearCache.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        clearCache.addClassName("chae-button");
        host.add(settingRow(Ui.tr("settings.clearCache"),
                Ui.tr("settings.clearCacheDescription"), clearCache));

        clearedNotice = Dom.span("", "settings-notice");
        clearedNotice.setVisible(false);
        host.add(clearedNotice);
        return host;
    }

    private void confirmClearData() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("settings.clearConfirmTitle"));
        dialog.add(Dom.p(Ui.tr("settings.clearConfirmBody"), "chae-muted"));
        Button cancel = new Button(Ui.tr("common.cancel"), event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button confirm = new Button(Ui.tr("settings.confirmClear"), event -> {
            UiState.get().clearAllLocalData();
            dialog.close();
            if (clearedNotice != null) {
                clearedNotice.setText(Ui.tr("settings.dataCleared"));
                clearedNotice.setVisible(true);
            }
        });
        confirm.addClassName("chae-button");
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void openShortcutsDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("reader.shortcutsTitle"));
        dialog.add(Dom.p(Ui.tr("reader.help"), "chae-muted"));
        Div list = Dom.div("shortcut-list");
        addShortcut(list, Ui.tr("reader.keyNextPage"), "PageDown", "Space");
        addShortcut(list, Ui.tr("reader.keyPreviousPage"), "PageUp");
        addShortcut(list, Ui.tr("reader.keyScroll"), "←", "→", "Home", "End");
        addShortcut(list, Ui.tr("reader.keyZoomIn"), "+", "-", "0");
        addShortcut(list, Ui.tr("reader.keyClose"), "Escape");
        dialog.add(list);
        Button close = new Button(Ui.tr("common.close"), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private void addShortcut(Div host, String label, String... keys) {
        Div row = Dom.div("shortcut-row");
        row.add(Dom.span(label, "shortcut-label"));
        Div keysHost = Dom.div("shortcut-keys");
        for (String key : keys) {
            keysHost.add(Dom.span(key, "kbd"));
        }
        row.add(keysHost);
        host.add(row);
    }

    private Div settingRow(String title, String description, Component control) {
        Div row = Dom.div("setting-row");
        Div text = Dom.div("setting-text");
        text.add(Dom.span(title, "setting-title"));
        if (description != null) {
            text.add(Dom.p(description, "chae-muted", "setting-description"));
        }
        row.add(text);
        Div controlHost = Dom.div("setting-control");
        controlHost.add(control);
        row.add(controlHost);
        return row;
    }

    private <T> Select<T> select(Map<T, String> options, T current, Consumer<T> onChange) {
        Select<T> select = new Select<>();
        List<T> items = new ArrayList<>(options.keySet());
        select.setItems(items);
        select.setItemLabelGenerator(item -> options.getOrDefault(item, String.valueOf(item)));
        select.setValue(options.containsKey(current) ? current : (items.isEmpty() ? null : items.get(0)));
        select.addClassName("chae-select");
        select.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                onChange.accept(event.getValue());
            }
        });
        return select;
    }

    private Component checkbox(String label, boolean value, Consumer<Boolean> onChange) {
        boolean[] checked = {value};
        Span knob = Dom.span("", "settings-switch-knob");
        knob.getElement().setAttribute("aria-hidden", "true");
        Span track = Dom.span("", "settings-switch-track");
        track.getElement().setAttribute("aria-hidden", "true");
        track.add(knob);
        Span stateLabel = Dom.span(Ui.tr(value ? "settings.on" : "settings.off"),
                "settings-switch-state");

        Button toggle = new Button();
        toggle.addClassName("settings-switch");
        toggle.getElement().setAttribute("role", "switch");
        toggle.getElement().setAttribute("aria-label", label);
        toggle.getElement().setAttribute("aria-checked", Boolean.toString(value));
        if (value) {
            toggle.addClassName("is-on");
        }
        toggle.getElement().appendChild(track.getElement(), stateLabel.getElement());
        toggle.addClickListener(event -> {
            checked[0] = !checked[0];
            toggle.getElement().setAttribute("aria-checked", Boolean.toString(checked[0]));
            toggle.getElement().getClassList().set("is-on", checked[0]);
            stateLabel.setText(Ui.tr(checked[0] ? "settings.on" : "settings.off"));
            onChange.accept(checked[0]);
        });
        return toggle;
    }
}
