package cv.yuhatine.chae.upstream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamParams;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpstreamParamsTest {

    private static final String UUID = "11111111-1111-1111-1111-111111111111";

    @Test
    void slugTokensMatchLegacyBehavior() {
        assertThat(UpstreamParams.toSlugToken(" A-Z ")).isEqualTo("a-z");
        assertThat(UpstreamParams.toSlugToken("Top Rated!")).isEqualTo("top-rated");
        assertThat(UpstreamParams.toSlugToken("a--b")).isEqualTo("a--b");
        assertThat(UpstreamParams.toSlugToken("O'Brien")).isEqualTo("obrien");
        assertThat(UpstreamParams.toSlugToken("---")).isEmpty();
    }

    @Test
    void normalizesAliasesAndDefaults() {
        UpstreamParams.NormalizedList normalized = UpstreamParams.normalizeListOptions(
                UpstreamParams.ListOptions.builder()
                        .status("berlangsung")
                        .sort("A-Z")
                        .genre(List.of("BL, action"))
                        .limit(10)
                        .page(3)
                        .build());
        assertThat(normalized.filters().status()).isEqualTo("ongoing");
        assertThat(normalized.filters().sort()).isEqualTo("title");
        assertThat(normalized.filters().sortOrder()).isEqualTo("asc");
        assertThat(normalized.filters().sortLabel()).isEqualTo("A-Z");
        assertThat(normalized.filters().genre()).containsExactly("boys-love", "action");
        assertThat(normalized.offset()).isEqualTo(20);
        assertThat(normalized.params().get("sort")).isEqualTo("title");
    }

    @Test
    void cacheKeyIsCanonical() {
        String key = UpstreamParams.listCacheKey(UpstreamParams.ListOptions.builder()
                .q("Solo Leveling")
                .limit(24)
                .build());
        assertThat(key).isEqualTo("limit=24&offset=0&q=Solo+Leveling&sort=latest&sort_order=desc");
    }

    @Test
    void rejectsUnknownValues() {
        assertThatThrownBy(() -> UpstreamParams.normalizeListOptions(
                UpstreamParams.ListOptions.builder().status("bogus").build()))
                .isInstanceOf(UpstreamException.class)
                .hasMessageContaining("invalid query")
                .extracting(ex -> ((UpstreamException) ex).kind())
                .isEqualTo(UpstreamError.INVALID_QUERY);
        assertThatThrownBy(() -> UpstreamParams.canonicalPopularPeriod("yearly"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.canonicalTaxonomyType("planet"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.validateCursor("bad cursor!"))
                .isInstanceOf(UpstreamException.class);
    }

    @Test
    void resolvesPeriodsTypesAndSlugs() {
        assertThat(UpstreamParams.canonicalPopularPeriod("mingguan")).isEqualTo("weekly");
        assertThat(UpstreamParams.canonicalPopularPeriod(null)).isEqualTo("daily");
        assertThat(UpstreamParams.canonicalTaxonomyType(null)).isEqualTo("genre");
        assertThat(UpstreamParams.canonicalRecommendationSlug("")).isEqualTo("home");
        assertThat(UpstreamParams.canonicalRecommendationSlug("Home Hero")).isEqualTo("home-hero");
    }

    @Test
    void extractsIdentifiersFromUuidsAndSupportedUrls() {
        assertThat(UpstreamParams.extractId(UUID.toUpperCase(), "series")).isEqualTo(UUID);
        assertThat(UpstreamParams.extractId("https://s1.shinigami.mx/series/" + UUID, "series"))
                .isEqualTo(UUID);
        assertThat(UpstreamParams.extractId("https://s2.shinigami.mx/series/" + UUID, "series"))
                .isEqualTo(UUID);
        assertThat(UpstreamParams.extractId("https://s2.shinigami.mx/chapter/" + UUID, "chapter"))
                .isEqualTo(UUID);
        assertThat(UpstreamParams.extractId("https://shinigami.mx/chapter/" + UUID, "chapter"))
                .isEqualTo(UUID);
        assertThatThrownBy(() -> UpstreamParams.extractId("https://evil.example/series/" + UUID, "series"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.extractId("http://s1.shinigami.mx/series/" + UUID, "series"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.extractId(UUID + "?x=1", "series"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.extractId("https://s1.shinigami.mx/series/" + UUID + "?x=1", "series"))
                .isInstanceOf(UpstreamException.class);
        assertThatThrownBy(() -> UpstreamParams.extractId("not-a-uuid", "series"))
                .isInstanceOf(UpstreamException.class);
    }

    @Test
    void clampsLikeLegacyCode() {
        assertThat(UpstreamParams.clamp(0, 24, 1, 100)).isEqualTo(24);
        assertThat(UpstreamParams.clamp(-5, 24, 1, 100)).isEqualTo(1);
        assertThat(UpstreamParams.clamp(500, 24, 1, 100)).isEqualTo(100);
    }
}
