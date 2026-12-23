package cv.yuhatine.chae.ui.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.Route;
import cv.yuhatine.chae.ui.MainLayout;
import cv.yuhatine.chae.ui.components.EmptyPanel;
import cv.yuhatine.chae.ui.components.PageHeader;
import cv.yuhatine.chae.ui.state.LibraryExport;
import cv.yuhatine.chae.ui.state.LibraryRecord;
import cv.yuhatine.chae.ui.state.LibraryRefresher;
import cv.yuhatine.chae.ui.state.ProgressRecord;
import cv.yuhatine.chae.ui.state.UiState;
import cv.yuhatine.chae.ui.support.BrowserStore;
import cv.yuhatine.chae.ui.support.Dom;
import cv.yuhatine.chae.ui.support.Ui;
import com.vaadin.flow.server.streams.InMemoryUploadHandler;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Saved comics with refresh, progress, export/import and clear controls. */
@Route("library")
public class LibraryView extends MainLayout {

    private Span notice;

    @Override
    protected Component buildContent() {
        setPageTitle(Ui.tr("library.title"));
        Div container = Dom.div("container-content", "chae-page");
        UiState state = UiState.get();
        List<LibraryRecord> items = sorted(state);

        Div heading = Dom.div("library-heading");
        heading.add(new PageHeader(Ui.tr("library.title"), Ui.tr("library.description")));
        Button refresh = new Button(Ui.tr("library.refresh"), event -> refreshLibrary());
        refresh.addClassName("chae-button");
        refresh.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        heading.add(refresh);
        container.add(heading);

        Div summary = Dom.div("library-summary");
        summary.add(Dom.span(Ui.fmt("library.savedCount", Map.of("count", items.size())), "chae-meta"));
        Long lastRun = state.refreshStatus().lastRunAt() != null
                ? state.refreshStatus().lastRunAt()
                : (state.lastRefresh() > 0 ? state.lastRefresh() : null);
        String checked = lastRun != null
                ? Ui.fmt("library.lastUpdated",
                        Map.of("date", Ui.formatDate(java.time.Instant.ofEpochMilli(lastRun).toString())))
                : Ui.tr("library.neverChecked");
        summary.add(Dom.span(checked, "chae-meta"));
        summary.add(Dom.span(statusMessage(state), "chae-meta"));
        container.add(summary);

        notice = Dom.span("", "library-notice");
        String pendingNotice = state.consumeNotice();
        if (pendingNotice != null) {
            notice.setText(pendingNotice);
        } else {
            notice.setVisible(false);
        }
        container.add(notice);

        if (items.isEmpty()) {
            container.add(new EmptyPanel(Ui.tr("library.emptyTitle"), Ui.tr("library.emptyBody"),
                    "/search", Ui.tr("library.browse")));
        } else {
            Div list = Dom.div("library-list");
            for (LibraryRecord record : items) {
                list.add(buildRow(state, record));
            }
            container.add(list);
        }
        container.add(buildDataSection(state, items));
        return container;
    }

    private Component buildRow(UiState state, LibraryRecord record) {
        Div row = Dom.div("library-row");
        Anchor coverLink = new Anchor("/series/" + record.id());
        coverLink.add(Dom.cover(record.cover(), record.title(),
                Ui.fmt("a11y.coverOf", Map.of("title", record.title())), false,
                "library-cover"));
        row.add(coverLink);

        Div body = Dom.div("library-row-body");
        Div titleLine = Dom.div("library-title-line");
        Anchor title = new Anchor("/series/" + record.id(), record.title());
        title.addClassName("library-title");
        titleLine.add(title);
        if (record.showsNewChapter()) {
            titleLine.add(Dom.span(Ui.tr("library.newChapter"), "library-badge"));
        }
        body.add(titleLine);

        List<String> meta = new ArrayList<>();
        if (record.format() != null) {
            meta.add(record.format());
        }
        if (record.status() != null) {
            meta.add(record.status());
        }
        body.add(Dom.span(String.join(" · ", meta), "chae-meta"));

        String latest = record.latestChapter() != null && record.latestChapter().number() != null
                ? Ui.fmt("library.chapter", Map.of("number", record.latestChapter().number()))
                : Ui.tr("library.noProgress");
        Optional<ProgressRecord> seriesProgress = state.seriesProgress(record.id());
        String line = latest;
        if (seriesProgress.isPresent()) {
            ProgressRecord recordProgress = seriesProgress.get();
            line += " · " + Ui.fmt("library.progress",
                    Map.of("page", recordProgress.page(), "total", recordProgress.totalPages()));
        }
        body.add(Dom.span(line, "chae-meta"));
        if (record.lastCheckedAt() != null) {
            body.add(Dom.span(Ui.fmt("library.lastUpdated",
                    Map.of("date", Ui.formatDate(java.time.Instant
                            .ofEpochMilli(record.lastCheckedAt()).toString()))), "chae-meta"));
        }
        if (record.lastError() != null) {
            body.add(Dom.span(Ui.tr("library.statusError"), "chae-error-text"));
        }
        row.add(body);

        Div actions = Dom.div("library-row-actions");
        String continueHref = seriesProgress.isPresent()
                ? "/reader/" + record.id() + "/" + seriesProgress.get().chapterId()
                : "/series/" + record.id();
        Anchor open = new Anchor(continueHref, seriesProgress.isPresent()
                ? Ui.tr("library.continue") : Ui.tr("library.openSeries"));
        open.addClassName("chae-secondary-link");
        Button remove = new Button(Ui.tr("library.remove"), event -> UiState.get().removeLibrary(record.id()));
        remove.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        remove.addClassName("chae-button");
        remove.getElement().setAttribute("aria-label", Ui.tr("library.remove") + ": " + record.title());
        actions.add(open, remove);
        row.add(actions);
        return row;
    }

    private Component buildDataSection(UiState state, List<LibraryRecord> items) {
        Div section = Dom.div("library-data");
        section.add(Dom.h2(Ui.tr("library.dataTitle"), "chae-section-title"));
        section.add(Dom.p(Ui.tr("library.exportHint"), "chae-muted"));

        Div actions = Dom.div("library-data-actions");
        Button export = new Button(Ui.tr("library.export"), event -> BrowserStore.downloadJson(
                "chae-library-" + java.time.LocalDate.now() + ".json", state.toLibraryExport()));
        export.addClassName("chae-button");
        export.setEnabled(!items.isEmpty());
        actions.add(export);

        InMemoryUploadHandler handler = new InMemoryUploadHandler((metadata, data) -> {
            String text = new String(data, StandardCharsets.UTF_8);
            Optional<List<LibraryRecord>> parsed = LibraryExport.parse(text);
            UI ui = UI.getCurrent();
            if (ui == null) {
                return;
            }
            ui.access(() -> {
                UiState current = UiState.get();
                if (parsed.isEmpty()) {
                    current.setPendingNotice(Ui.tr("library.importError"));
                    current.notifyListeners();
                } else {
                    current.setPendingNotice(Ui.fmt("library.importSuccess",
                            Map.of("count", parsed.get().size())));
                    current.replaceLibrary(parsed.get());
                }
            });
        });
        Upload upload = new Upload(handler);
        upload.setAcceptedFileTypes("application/json", ".json");
        upload.setMaxFiles(1);
        upload.setDropAllowed(false);
        upload.setAutoUpload(true);
        upload.setUploadButton(new Button(Ui.tr("library.import")));
        actions.add(upload);
        upload.addFileRejectedListener(event -> showNotice(Ui.tr("library.importError")));

        Button clear = new Button(Ui.tr("library.reset"), event -> confirmClear());
        clear.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        clear.addClassName("chae-button");
        actions.add(clear);
        section.add(actions);
        section.add(Dom.p(Ui.tr("library.importHint"), "chae-meta"));
        return section;
    }

    private void confirmClear() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Ui.tr("library.resetConfirmTitle"));
        dialog.add(Dom.p(Ui.tr("library.resetConfirmBody"), "chae-muted"));
        Button cancel = new Button(Ui.tr("common.cancel"), event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button confirm = new Button(Ui.tr("library.confirmReset"), event -> {
            UiState.get().clearLibraryAndProgress();
            dialog.close();
        });
        confirm.addClassName("chae-button");
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void refreshLibrary() {
        UiState state = UiState.get();
        if (state.library().isEmpty()) {
            return;
        }
        LibraryRefresher refresher = Ui.bean(LibraryRefresher.class);
        if (refresher == null) {
            return;
        }
        LibraryRefresher.Result result = refresher.refresh(new ArrayList<>(state.library().values()));
        state.applyRefreshResult(result);
    }

    private void showNotice(String text) {
        if (notice == null) {
            return;
        }
        notice.setText(text);
        notice.setVisible(true);
    }

    private String statusMessage(UiState state) {
        String mode = state.refreshStatus().mode();
        if (mode == null) {
            return Ui.tr("library.statusOk");
        }
        return switch (mode) {
            case "partial" -> Ui.fmt("library.statusPartial",
                    Map.of("count", state.refreshStatus().failedCount()));
            case "rate_limited" -> Ui.fmt("library.statusRateLimited", Map.of("seconds", 60));
            case "offline" -> Ui.tr("library.statusOffline");
            case "error" -> Ui.tr("library.statusError");
            default -> Ui.tr("library.statusOk");
        };
    }

    private List<LibraryRecord> sorted(UiState state) {
        List<LibraryRecord> items = new ArrayList<>(state.library().values());
        items.sort((a, b) -> {
            int aNew = a.showsNewChapter() ? 1 : 0;
            int bNew = b.showsNewChapter() ? 1 : 0;
            if (aNew != bNew) {
                return bNew - aNew;
            }
            return Long.compare(b.updatedAt(), a.updatedAt());
        });
        return items;
    }
}
