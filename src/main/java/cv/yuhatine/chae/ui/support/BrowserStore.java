package cv.yuhatine.chae.ui.support;

import com.vaadin.flow.component.UI;

/** Typed wrappers for the browser storage bridge (see frontend/chae-bridge.js). */
public final class BrowserStore {

    private BrowserStore() {
    }

    private static void exec(String script, Object... args) {
        UI ui = UI.getCurrent();
        if (ui == null) {
            return;
        }
        ui.getPage().executeJs(script, args);
    }

    public static void storePreferences(String storageJson) {
        exec("window.chaeBridge && window.chaeBridge.storePreferences($0)", storageJson);
    }

    public static void applyPreferences(String stateJson) {
        exec("window.chaeBridge && window.chaeBridge.applyPreferences($0)", stateJson);
    }

    public static void putLibrary(String json) {
        exec("window.chaeBridge && window.chaeBridge.putLibrary($0)", json);
    }

    public static void deleteLibrary(String id) {
        exec("window.chaeBridge && window.chaeBridge.deleteLibrary($0)", id);
    }

    public static void replaceLibrary(String arrayJson) {
        exec("window.chaeBridge && window.chaeBridge.replaceLibrary($0)", arrayJson);
    }

    public static void clearLibrary() {
        exec("window.chaeBridge && window.chaeBridge.clearLibrary()");
    }

    public static void putProgress(String json) {
        exec("window.chaeBridge && window.chaeBridge.putProgress($0)", json);
    }

    public static void clearProgress() {
        exec("window.chaeBridge && window.chaeBridge.clearProgress()");
    }

    public static void setLastRefresh(long timestamp) {
        exec("window.chaeBridge && window.chaeBridge.setLastRefresh($0)", timestamp);
    }

    public static void clearLocalData() {
        exec("window.chaeBridge && window.chaeBridge.clearLocalData()");
    }

    public static void downloadJson(String filename, String content) {
        exec("window.chaeBridge && window.chaeBridge.downloadJson($0, $1)", filename, content);
    }

    public static void showStorageUsage(com.vaadin.flow.dom.Element element, String fallback) {
        exec("window.chaeBridge && window.chaeBridge.showStorageUsage($0, $1)", element, fallback);
    }

    public static void setupOfflineBanner() {
        exec("window.chaeBridge && window.chaeBridge.setupOfflineBanner()");
    }
}
