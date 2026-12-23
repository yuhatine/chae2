package cv.yuhatine.chae.images;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cv.yuhatine.chae.infrastructure.images.ImageError;
import cv.yuhatine.chae.infrastructure.images.ImageException;
import cv.yuhatine.chae.infrastructure.images.ImageRegistry;
import cv.yuhatine.chae.support.TestClock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ImageRegistryTest {

    private static final List<String> HOSTS = List.of("cdn.shinigami.gg");
    private static final byte[] KEY = new byte[32];

    static {
        for (int i = 0; i < KEY.length; i++) {
            KEY[i] = (byte) (i + 3);
        }
    }

    @Test
    void canonicalizesValidCdnUrls() {
        ImageRegistry.Resource resource =
                ImageRegistry.canonicalize("https://cdn.shinigami.gg/thumbnail/cover/a.jpg", HOSTS);
        assertThat(resource.host()).isEqualTo("cdn.shinigami.gg");
        assertThat(resource.path()).isEqualTo("/thumbnail/cover/a.jpg");
        assertThat(ImageRegistry.canonicalize("https://cdn.shinigami.gg:443/a/b.jpg", HOSTS).url())
                .isEqualTo("https://cdn.shinigami.gg/a/b.jpg");
    }

    @Test
    void rejectsUntrustedAndMalformedUrls() {
        List<String> bad = List.of(
                "http://cdn.shinigami.gg/a/b.jpg",
                "https://evil.example/a/b.jpg",
                "https://cdn.shinigami.gg/a/b.jpg?x=1",
                "https://cdn.shinigami.gg/a/b.jpg#frag",
                "https://cdn.shinigami.gg/a/../b.jpg",
                "https://cdn.shinigami.gg/a%2Fb.jpg",
                "https://cdn.shinigami.gg/a/b%00.jpg",
                "https://cdn.shinigami.gg/a",
                "https://cdn.shinigami.gg/a//b.jpg",
                "https://user:pass@cdn.shinigami.gg/a/b.jpg");
        for (String url : bad) {
            assertThatThrownBy(() -> ImageRegistry.canonicalize(url, HOSTS))
                    .as(url)
                    .isInstanceOf(ImageException.class)
                    .extracting(ex -> ((ImageException) ex).kind())
                    .isEqualTo(ImageError.INVALID_SOURCE);
        }
    }

    @Test
    void registersAndResolvesOpaqueHashes() {
        TestClock clock = new TestClock(Instant.parse("2026-01-01T00:00:00Z"));
        ImageRegistry registry = new ImageRegistry(KEY, List.of(), 10, Duration.ofHours(1), clock);
        String hash = registry.register("https://cdn.shinigami.gg/thumbnail/cover/a.jpg", HOSTS);
        assertThat(hash).hasSize(43).matches("[A-Za-z0-9_-]{43}");
        ImageRegistry.Resource resolved = registry.resolve(hash);
        assertThat(resolved.url()).isEqualTo("https://cdn.shinigami.gg/thumbnail/cover/a.jpg");

        String unknown = "A".repeat(43);
        assertThatThrownBy(() -> registry.resolve(unknown))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.UNKNOWN_HASH);
        assertThatThrownBy(() -> registry.resolve("short"))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.MALFORMED_HASH);

        clock.advance(Duration.ofHours(2));
        assertThatThrownBy(() -> registry.resolve(hash))
                .extracting(ex -> ((ImageException) ex).kind())
                .isEqualTo(ImageError.UNKNOWN_HASH);
    }

    @Test
    void boundsRegistrySize() {
        ImageRegistry registry = new ImageRegistry(KEY, List.of(), 2, Duration.ofHours(1));
        registry.register("https://cdn.shinigami.gg/a/1.jpg", HOSTS);
        registry.register("https://cdn.shinigami.gg/a/2.jpg", HOSTS);
        registry.register("https://cdn.shinigami.gg/a/3.jpg", HOSTS);
        assertThat(registry.size()).isEqualTo(2);
    }

    @Test
    void buildsChapterImageUrlsSafely() {
        ImageRegistry.Resource resource = ImageRegistry.buildChapterImageUrl(
                "https://cdn.shinigami.gg", "/chapter/x/", "page-0001.jpg", HOSTS);
        assertThat(resource.url()).isEqualTo("https://cdn.shinigami.gg/chapter/x/page-0001.jpg");
        assertThatThrownBy(() -> ImageRegistry.buildChapterImageUrl(
                "https://cdn.shinigami.gg", "/chapter/../secret/", "page-0001.jpg", HOSTS))
                .isInstanceOf(ImageException.class);
        assertThatThrownBy(() -> ImageRegistry.buildChapterImageUrl(
                "https://evil.example", "/chapter/x/", "page-0001.jpg", HOSTS))
                .isInstanceOf(ImageException.class);
        assertThatThrownBy(() -> ImageRegistry.buildChapterImageUrl(
                "https://cdn.shinigami.gg", "/chapter/x/", "../page.jpg", HOSTS))
                .isInstanceOf(ImageException.class);
    }
}
