package com.studytrack.api.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

import java.time.Duration;

/**
 * Caching. In memory (Caffeine, as in Folio Pro) for the shared catalog, which many read and few change; admin
 * changes clear it. Browsers get an ETag for catalog answers, so an unchanged one is not sent again.
 * {@code app.cache.enabled=false} switches the server cache off (tests that write the tables directly).
 */
@Configuration
public class CacheConfig {
    public static final String CATALOG_TRACKS = "catalogTracks";
    public static final String CATALOG_SUBTOPICS = "catalogSubtopics";
    static final Duration CATALOG_TTL = Duration.ofMinutes(10);

    @Bean
    FilterRegistrationBean<ShallowEtagHeaderFilter> catalogEtagFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> filter = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        filter.addUrlPatterns("/api/v1/catalog/*");
        return filter;
    }

    @Configuration
    // Outside the transaction (order one before its advice), so a cache is cleared only after the change is saved.
    @EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
    @ConditionalOnProperty(name = "app.cache.enabled", matchIfMissing = true)
    static class ServerCache {
        @Bean
        CacheManager cacheManager() {
            CaffeineCacheManager manager = new CaffeineCacheManager();
            for (String name : new String[]{CATALOG_TRACKS, CATALOG_SUBTOPICS}) {
                manager.registerCustomCache(name, Caffeine.newBuilder()
                        .expireAfterWrite(CATALOG_TTL)
                        .maximumSize(200)
                        .recordStats()
                        .build());
            }
            manager.setAllowNullValues(false);
            return manager;
        }
    }
}
