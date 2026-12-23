package cv.yuhatine.chae.ui;

import static org.assertj.core.api.Assertions.assertThat;

import cv.yuhatine.chae.domain.ChapterLink;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.ui.state.LibraryExport;
import cv.yuhatine.chae.ui.state.LibraryRecord;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class LibraryRecordTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static Series series(String latestChapterId) {
        return new Series("11111111-1111-1111-1111-111111111111", "Example", null,
                "https://s1.shinigami.mx/series/x", "Manhwa", "Project", null, "Ongoing", null,
                8.5, null, 10, 100L, 5L, 20, new ChapterLink(latestChapterId, 12, "url", null),
                "/cdn-img/proxy/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", null, null, null,
                null, null, null, null, null, "2026-01-01T00:00:00Z", null);
    }

    @Test
    void normalizesValidRecord() {
        String json = """
                {"id":"abc","title":"Example","cover":null,"format":"Manhwa","status":"Ongoing",
                 "latestChapter":{"id":"c1","number":"12","releasedAt":null},"totalChapters":20,
                 "addedAt":1000,"updatedAt":2000,"lastCheckedAt":null,"seenChapterId":"c1",
                 "hasNewChapter":false,"lastError":null}
                """;
        Optional<LibraryRecord> record = LibraryRecord.normalize(MAPPER.readTree(json));
        assertThat(record).isPresent();
        assertThat(record.get().id()).isEqualTo("abc");
        assertThat(record.get().latestChapter().id()).isEqualTo("c1");
    }

    @Test
    void rejectsCorruptRecords() {
        assertThat(LibraryRecord.normalize(MAPPER.readTree("{\"id\":\"abc\"}"))).isEmpty();
        assertThat(LibraryRecord.normalize(MAPPER.readTree(
                "{\"id\":\"\",\"title\":\"x\",\"addedAt\":1,\"updatedAt\":1}"))).isEmpty();
        assertThat(LibraryRecord.normalize(MAPPER.readTree(
                "{\"id\":\"a\",\"title\":\"x\",\"addedAt\":-5,\"updatedAt\":1}"))).isEmpty();
        assertThat(LibraryRecord.normalize(MAPPER.readTree("null"))).isEmpty();
    }

    @Test
    void fromSeriesAndMergeRefreshDetectNewChapters() {
        long now = 1_000_000L;
        LibraryRecord record = LibraryRecord.fromSeries(series("c1"), now);
        assertThat(record.id()).isEqualTo("11111111-1111-1111-1111-111111111111");
        assertThat(record.seenChapterId()).isEqualTo("c1");
        assertThat(record.hasNewChapter()).isFalse();

        LibraryRecord updated = record.mergeRefresh(series("c2"), now + 5000);
        assertThat(updated.latestChapter().id()).isEqualTo("c2");
        assertThat(updated.hasNewChapter()).isTrue();
        assertThat(updated.showsNewChapter()).isTrue();
        assertThat(updated.lastCheckedAt()).isEqualTo(now + 5000);

        LibraryRecord seen = updated.markSeenChapter("c2");
        assertThat(seen.hasNewChapter()).isFalse();
        assertThat(seen.showsNewChapter()).isFalse();
    }

    @Test
    void exportRoundTripsAndValidatesVersion() {
        LibraryRecord record = LibraryRecord.fromSeries(series("c1"), 1000L);
        String exported = LibraryExport.serialize(List.of(record));
        Optional<List<LibraryRecord>> parsed = LibraryExport.parse(exported);
        assertThat(parsed).isPresent();
        assertThat(parsed.get()).hasSize(1);
        assertThat(parsed.get().get(0).id()).isEqualTo(record.id());

        assertThat(LibraryExport.parse("{\"version\":2,\"product\":\"chae\",\"items\":[]}")).isEmpty();
        assertThat(LibraryExport.parse("{\"version\":1,\"product\":\"other\",\"items\":[]}")).isEmpty();
        assertThat(LibraryExport.parse("{\"version\":1,\"product\":\"chae\",\"items\":[{}]}")).isEmpty();
        assertThat(LibraryExport.parse("not json")).isEmpty();
    }
}
