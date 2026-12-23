package cv.yuhatine.chae.ui.components;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Span;
import cv.yuhatine.chae.ui.state.UiState;

/**
 * Reads localStorage/IndexedDB through the bridge and hands the JSON snapshot
 * to UiState. The component stays in the DOM but is visually hidden.
 */
@Tag("chae-storage-sync")
@JsModule("./chae-bridge.js")
public class StorageSync extends Span {

    public StorageSync() {
        getElement().setAttribute("aria-hidden", "true");
        getElement().getStyle().set("display", "none");
    }

    public void start() {
        getElement().executeJs(
                "window.chaeBridge.read()"
                        + ".then(json => this.$server.receiveStorage(json))"
                        + ".catch(() => this.$server.receiveStorage('{\"storageUnavailable\":true}'))");
    }

    @ClientCallable
    public void receiveStorage(String json) {
        UiState.get().load(json);
    }
}
