package cv.yuhatine.chae.ui.state;

import com.vaadin.flow.component.UI;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.support.BrowserStore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Per-browser-session view of the browser-persisted data (preferences,
 * library, reading progress). The browser remains the canonical store; every
 * mutation is written through the JS bridge before local state changes.
 */
public class UiState {

    public record RefreshStatus(String mode, Long lastRunAt, int updatedCount, int failedCount) {
        public static RefreshStatus idle() {
            return new RefreshStatus(null, null, 0, 0);
        }
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Map<UI, UiState> STATES = new WeakHashMap<>();

    private Preferences preferences = Preferences.defaults();
    private final LinkedHashMap<String, LibraryRecord> library = new LinkedHashMap<>();
    private final LinkedHashMap<String, ProgressRecord> progress = new LinkedHashMap<>();
    private boolean loaded;
    private long lastRefresh;
    private boolean autoRefreshChecked;
    private RefreshStatus refreshStatus = RefreshStatus.idle();
    private String pendingNotice;
    private final List<Runnable> listeners = new ArrayList<>();
    private boolean storageUnavailable;

    public static UiState get() {
        UI ui = UI.getCurrent();
        if (ui == null) {
            return new UiState();
        }
        synchronized (STATES) {
            return STATES.computeIfAbsent(ui, key -> new UiState());
        }
    }

    public boolean isLoaded() {
        return loaded;
    }

    public boolean isStorageUnavailable() {
        return storageUnavailable;
    }

    public Preferences preferences() {
        return preferences;
    }

    public Map<String, LibraryRecord> library() {
        return library;
    }

    public Map<String, ProgressRecord> progress() {
        return progress;
    }

    public long lastRefresh() {
        return lastRefresh;
    }

    public RefreshStatus refreshStatus() {
        return refreshStatus;
    }

    public void setRefreshStatus(RefreshStatus status) {
        this.refreshStatus = status;
    }

    public boolean isAutoRefreshChecked() {
        return autoRefreshChecked;
    }

    public void markAutoRefreshChecked() {
        this.autoRefreshChecked = true;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    public String consumeNotice() {
        String value = pendingNotice;
        pendingNotice = null;
        return value;
    }

    public void setPendingNotice(String notice) {
        this.pendingNotice = notice;
    }

    public void notifyListeners() {
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    /** Loads the JSON snapshot returned by window.chaeBridge.read(). */
    public void load(String json) {
        try {
            JsonNode root = MAPPER.readTree(json == null ? "{}" : json);
            if (root == null || !root.isObject()) {
                this.loaded = true;
                return;
            }
            JsonNode prefs = root.get("preferences");
            if (prefs != null && !prefs.isNull()) {
                if (prefs.isTextual()) {
                    preferences = Preferences.fromJson(prefs.asText());
                } else {
                    preferences = Preferences.normalize(prefs);
                }
            }
            library.clear();
            JsonNode libraryNode = root.get("library");
            if (libraryNode != null && libraryNode.isArray()) {
                for (JsonNode item : libraryNode) {
                    LibraryRecord.normalize(item).ifPresent(record -> library.put(record.id(), record));
                }
            }
            progress.clear();
            JsonNode progressNode = root.get("progress");
            if (progressNode != null && progressNode.isArray()) {
                for (JsonNode item : progressNode) {
                    ProgressRecord.normalize(item)
                            .ifPresent(record -> progress.put(record.chapterId(), record));
                }
            }
            JsonNode lastRefreshNode = root.get("lastRefresh");
            if (lastRefreshNode != null && lastRefreshNode.isNumber()) {
                lastRefresh = lastRefreshNode.longValue();
            }
            if (root.has("storageUnavailable") && root.get("storageUnavailable").booleanValue(false)) {
                storageUnavailable = true;
            }
            loaded = true;
        } catch (RuntimeException ex) {
            loaded = true;
            storageUnavailable = true;
        }
        notifyListeners();
    }

    public void setPreferences(Preferences updated) {
        setPreferences(updated, true);
    }

    public void setPreferences(Preferences updated, boolean notify) {
        this.preferences = updated;
        BrowserStore.storePreferences(updated.toStorageJson());
        BrowserStore.applyPreferences(updated.toStateJson());
        if (notify) {
            notifyListeners();
        }
    }

    public void applyDocumentPreferences() {
        BrowserStore.applyPreferences(preferences.toStateJson());
    }

    public void saveSeries(Series series) {
        LibraryRecord record = LibraryRecord.fromSeries(series, System.currentTimeMillis());
        library.put(record.id(), record);
        BrowserStore.putLibrary(MAPPER.writeValueAsString(record.toMap()));
        notifyListeners();
    }

    public void removeLibrary(String id) {
        library.remove(id);
        BrowserStore.deleteLibrary(id);
        notifyListeners();
    }

    public void markSeen(String id) {
        markSeen(id, true);
    }

    public void markSeen(String id, boolean notify) {
        LibraryRecord existing = library.get(id);
        if (existing == null) {
            return;
        }
        LibraryRecord updated = existing.markSeen();
        if (updated.equals(existing)) {
            return;
        }
        library.put(id, updated);
        BrowserStore.putLibrary(MAPPER.writeValueAsString(updated.toMap()));
        if (notify) {
            notifyListeners();
        }
    }

    public void markSeenChapter(String id, String chapterId) {
        markSeenChapter(id, chapterId, true);
    }

    public void markSeenChapter(String id, String chapterId, boolean notify) {
        LibraryRecord existing = library.get(id);
        if (existing == null) {
            return;
        }
        LibraryRecord updated = existing.markSeenChapter(chapterId);
        if (updated.equals(existing)) {
            return;
        }
        library.put(id, updated);
        BrowserStore.putLibrary(MAPPER.writeValueAsString(updated.toMap()));
        if (notify) {
            notifyListeners();
        }
    }

    public void replaceLibrary(List<LibraryRecord> records) {
        library.clear();
        List<Object> rows = new ArrayList<>();
        for (LibraryRecord record : records) {
            library.put(record.id(), record);
            rows.add(record.toMap());
        }
        BrowserStore.replaceLibrary(MAPPER.writeValueAsString(rows));
        notifyListeners();
    }

    public void clearLibraryAndProgress() {
        library.clear();
        progress.clear();
        lastRefresh = 0;
        BrowserStore.clearLibrary();
        BrowserStore.clearProgress();
        BrowserStore.setLastRefresh(0);
        notifyListeners();
    }

    public void clearAllLocalData() {
        library.clear();
        progress.clear();
        preferences = Preferences.defaults();
        lastRefresh = 0;
        BrowserStore.clearLocalData();
        BrowserStore.applyPreferences(preferences.toStateJson());
        notifyListeners();
    }

    public void saveProgress(ProgressRecord record) {
        ProgressRecord existing = progress.get(record.chapterId());
        if (existing != null && existing.equals(record)) {
            return;
        }
        progress.put(record.chapterId(), record);
        BrowserStore.putProgress(MAPPER.writeValueAsString(record.toMap()));
    }

    public Optional<ProgressRecord> chapterProgress(String chapterId) {
        return Optional.ofNullable(progress.get(chapterId));
    }

    public Optional<ProgressRecord> seriesProgress(String seriesId) {
        return progress.values().stream()
                .filter(record -> record.seriesId().equals(seriesId))
                .max((a, b) -> Long.compare(a.updatedAt(), b.updatedAt()));
    }

    public void setLastRefresh(long timestamp) {
        this.lastRefresh = timestamp;
        BrowserStore.setLastRefresh(timestamp);
    }

    public void applyRefreshResult(LibraryRefresher.Result result) {
        for (LibraryRecord record : result.records()) {
            library.put(record.id(), record);
            BrowserStore.putLibrary(MAPPER.writeValueAsString(record.toMap()));
        }
        this.lastRefresh = result.runAt();
        BrowserStore.setLastRefresh(result.runAt());
        this.refreshStatus = new RefreshStatus(result.mode(), result.runAt(),
                result.updatedCount(), result.failedCount());
        notifyListeners();
    }

    public String toLibraryExport() {
        return LibraryExport.serialize(new ArrayList<>(library.values()));
    }
}
