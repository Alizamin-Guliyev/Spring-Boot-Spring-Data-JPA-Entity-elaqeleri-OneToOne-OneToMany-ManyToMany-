package az.iktex.organization.structure.testders.response;

import java.util.List;

public record CacheStatsResponse(
        long secondLevelCacheHitCount,
        long secondLevelCacheMissCount,
        long secondLevelCachePutCount,
        long queryCacheHitCount,
        long queryCacheMissCount,
        long queryCachePutCount,
        List<RegionStats> regions
) {

    public record RegionStats(
            String region,
            long hitCount,
            long missCount,
            long putCount,
            long elementCount
    ) {
    }
}
