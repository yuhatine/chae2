package cv.yuhatine.chae.application;

import cv.yuhatine.chae.config.ChaeProperties;
import cv.yuhatine.chae.domain.ChapterDetail;
import cv.yuhatine.chae.domain.ChapterList;
import cv.yuhatine.chae.domain.FilterOptions;
import cv.yuhatine.chae.domain.Home;
import cv.yuhatine.chae.domain.PopularList;
import cv.yuhatine.chae.domain.Recommendation;
import cv.yuhatine.chae.domain.RecommendationList;
import cv.yuhatine.chae.domain.Reviews;
import cv.yuhatine.chae.domain.Series;
import cv.yuhatine.chae.domain.SeriesList;
import cv.yuhatine.chae.domain.SimilarSeries;
import cv.yuhatine.chae.domain.TaxonomyList;
import cv.yuhatine.chae.infrastructure.cache.ResponseCache;
import cv.yuhatine.chae.infrastructure.upstream.ShinigamiClient;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamParams;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Cached application service shared by REST controllers and Vaadin views.
 */
public class CatalogService {

    private final ShinigamiClient client;
    private final ResponseCache cache;
    private final ObjectMapper mapper;
    private final ChaeProperties.Cache ttl;
    private final Duration loadTimeout;

    public CatalogService(ShinigamiClient client, ResponseCache cache, ObjectMapper mapper,
            ChaeProperties properties) {
        this.client = client;
        this.cache = cache;
        this.mapper = mapper;
        this.ttl = properties.getCache();
        Duration base = properties.getUpstream().getTimeout();
        this.loadTimeout = base == null ? Duration.ofSeconds(30) : base.multipliedBy(2);
    }

    private <T> T cached(String key, Duration ttlValue, TypeReference<T> type, Supplier<T> loader) {
        byte[] data;
        try {
            data = cache.getOrLoad(key, ttlValue, loadTimeout, () -> mapper.writeValueAsBytes(loader.get()));
        } catch (ResponseCache.CacheTimeoutException ex) {
            throw new UpstreamException(UpstreamError.UPSTREAM, "timed out");
        } catch (UpstreamException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof UpstreamException upstream) {
                throw upstream;
            }
            throw new UpstreamException(UpstreamError.UPSTREAM, "request failed");
        }
        try {
            return mapper.readValue(data, type);
        } catch (RuntimeException ex) {
            throw new UpstreamException(UpstreamError.SCHEMA, "decode cached response");
        }
    }

    public Home home(int limit) {
        return cached("home:" + limit, ttl.getTtlHome(), new TypeReference<Home>() {
        }, () -> client.home(limit));
    }

    public SeriesList list(UpstreamParams.ListOptions options) {
        String key = "list:" + UpstreamParams.listCacheKey(options);
        return cached(key, ttl.getTtlList(), new TypeReference<SeriesList>() {
        }, () -> client.listSeries(options));
    }

    public PopularList popular(String period, String cursor, int limit) {
        String canonicalPeriod = UpstreamParams.canonicalPopularPeriod(period);
        String key = "popular:" + canonicalPeriod + ":" + (cursor == null ? "" : cursor) + ":" + limit;
        return cached(key, ttl.getTtlPopular(), new TypeReference<PopularList>() {
        }, () -> client.popular(canonicalPeriod, cursor, limit));
    }

    public List<RecommendationList> recommendationLists() {
        return cached("recommendations:lists", ttl.getTtlTaxonomy(),
                new TypeReference<List<RecommendationList>>() {
                }, client::recommendationLists);
    }

    public Recommendation recommendations(String slug) {
        String canonicalSlug = UpstreamParams.canonicalRecommendationSlug(slug);
        return cached("recommendations:" + canonicalSlug, ttl.getTtlDetail(),
                new TypeReference<Recommendation>() {
                }, () -> client.recommendations(canonicalSlug));
    }

    public TaxonomyList taxonomies(String type, int limit, int offset) {
        String canonicalType = UpstreamParams.canonicalTaxonomyType(type);
        String key = "taxonomy:" + canonicalType + ":" + limit + ":" + offset;
        return cached(key, ttl.getTtlTaxonomy(), new TypeReference<TaxonomyList>() {
        }, () -> client.taxonomies(canonicalType, limit, offset));
    }

    public FilterOptions filters() {
        return cached("filters:all", ttl.getTtlTaxonomy(), new TypeReference<FilterOptions>() {
        }, client::filterOptions);
    }

    public Series detail(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        return cached("detail:" + id, ttl.getTtlDetail(), new TypeReference<Series>() {
        }, () -> client.detail(id));
    }

    public SimilarSeries similar(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        return cached("similar:" + id, ttl.getTtlDetail(), new TypeReference<SimilarSeries>() {
        }, () -> client.similar(id));
    }

    public Reviews reviews(String idOrUrl, String cursor, int limit) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        String key = "reviews:" + id + ":" + (cursor == null ? "" : cursor) + ":" + limit;
        return cached(key, ttl.getTtlReviews(), new TypeReference<Reviews>() {
        }, () -> client.reviews(id, cursor, limit));
    }

    public ChapterList chapters(String idOrUrl, String cursor, int limit, String sortOrder, boolean all) {
        String id = UpstreamParams.extractId(idOrUrl, "series");
        String key = "chapters:" + id + ":" + (cursor == null ? "" : cursor) + ":" + limit + ":"
                + (sortOrder == null ? "" : sortOrder) + ":" + all;
        return cached(key, ttl.getTtlChapters(), new TypeReference<ChapterList>() {
        }, () -> client.chapters(id, cursor, limit, sortOrder, all));
    }

    public ChapterDetail chapter(String idOrUrl) {
        String id = UpstreamParams.extractId(idOrUrl, "chapter");
        return cached("chapter:" + id, ttl.getTtlChapter(), new TypeReference<ChapterDetail>() {
        }, () -> client.chapter(id));
    }

    public ResponseCache.Stats cacheStats() {
        return cache.stats();
    }

    public ShinigamiClient upstream() {
        return client;
    }
}
