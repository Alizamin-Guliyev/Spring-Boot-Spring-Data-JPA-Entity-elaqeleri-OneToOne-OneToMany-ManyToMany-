package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.AuthorBook;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.response.CacheStatsResponse;
import jakarta.persistence.EntityManagerFactory;
import javax.cache.Cache;
import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.hibernate.cache.jcache.internal.JCacheRegionFactory;
import org.hibernate.cache.spi.access.SoftLock;
import org.hibernate.cache.spi.RegionFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.stat.CacheRegionStatistics;
import org.hibernate.stat.Statistics;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.stream.StreamSupport;

@Tag(name = "Cache", description = "Hibernate L2 cache statistikası və təmizlənməsi")
@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
public class CacheController {

    private final EntityManagerFactory entityManagerFactory;

    @Operation(summary = "L2 cache statistikası", description = "Hit / miss / put sayları və region-lardakı element sayı")
    @GetMapping("/stats")
    public CacheStatsResponse getStats() {
        Statistics statistics = statistics();
        List<CacheStatsResponse.RegionStats> regions = Arrays.stream(statistics.getSecondLevelCacheRegionNames())
                .sorted()
                .map(name -> {
                    CacheRegionStatistics region = statistics.getCacheRegionStatistics(name);
                    return new CacheStatsResponse.RegionStats(
                            name,
                            region.getHitCount(),
                            region.getMissCount(),
                            region.getPutCount(),
                            elementCount(name));
                })
                .toList();
        return new CacheStatsResponse(
                statistics.getSecondLevelCacheHitCount(),
                statistics.getSecondLevelCacheMissCount(),
                statistics.getSecondLevelCachePutCount(),
                statistics.getQueryCacheHitCount(),
                statistics.getQueryCacheMissCount(),
                statistics.getQueryCachePutCount(),
                regions);
    }

    // Bütün L2 cache-i təmizləyir (bütün region-lar)
    @Operation(summary = "Bütün cache-i təmizlə", description = "204 qaytarır")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void evictAll() {
        entityManagerFactory.getCache().evictAll();
        // JPA-nın evictAll() metodu Hibernate-də yalnız entity region-larını təmizləyir,
        // collection (author-authorBooks, book-authorBooks) və query cache qalır.
        // Ona görə Hibernate-in öz evictAllRegions() metodu ilə qalanları da təmizləyirik.
        entityManagerFactory.getCache().unwrap(org.hibernate.Cache.class).evictAllRegions();
    }

    // Yalnız bir region-u təmizləyir, məs. DELETE /api/cache/courses -> evict(Course.class)
    @Operation(summary = "Bir region-u təmizlə", description = "204 qaytarır. Naməlum region olarsa 400 (ERR-1011)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{region}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void evictRegion(@PathVariable String region) {
        entityManagerFactory.getCache().evict(entityClass(region));
    }

    // Statistikanı sıfırlayır (cache-in özü qalır)
    @Operation(summary = "Statistikanı sıfırla", description = "204 qaytarır")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/stats")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearStats() {
        statistics().clear();
    }

    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }

    // Hibernate-in öz getElementCountInMemory() metodu JCache üçün dəstəklənmir,
    // ona görə elementləri birbaşa Ehcache-dəki region-dan sayırıq.
    // SoftLock məlumat deyil: READ_WRITE yazılan elementi qısa müddət kilidləyir, onu saymırıq.
    private long elementCount(String region) {
        RegionFactory regionFactory = entityManagerFactory.unwrap(SessionFactoryImplementor.class)
                .getCache()
                .getRegionFactory();
        Cache<Object, Object> cache = ((JCacheRegionFactory) regionFactory).getCacheManager().getCache(region);
        if (cache == null) {
            return 0;
        }
        return StreamSupport.stream(cache.spliterator(), false)
                .filter(entry -> !(entry.getValue() instanceof SoftLock))
                .count();
    }

    private Class<?> entityClass(String region) {
        return switch (region) {
            case "departments" -> Department.class;
            case "courses" -> Course.class;
            case "authors" -> Author.class;
            case "books" -> Book.class;
            case "author-books" -> AuthorBook.class;
            default -> throw new InvalidRequestException(ErrorCode.CACHE_REGION_NOT_FOUND, region);
        };
    }
}
