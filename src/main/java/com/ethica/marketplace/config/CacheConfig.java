package com.ethica.marketplace.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

// What's cached and why:
//  - categories / rootCategories / categoryChildren: read on nearly every
//    product-browsing request, change rarely (admin-only writes) — a strong
//    cache candidate. Evicted on any category create/delete.
//  - productById: product detail pages get repeat hits; evicted on every
//    write path that could change what it returns (update/delete/variant
//    changes/images/publish) — see the @CacheEvict calls in ProductServiceImpl.
//
// Deliberately NOT cached: paginated product search/category-listing results —
// caching every distinct filter+page combination would grow unbounded and go
// stale the moment stock or price changes, for little benefit over caching
// the single-product lookups those result lists link to.
//
// This is a single-JVM, in-memory cache (Caffeine) — fine for one app
// instance. If you ever scale to multiple instances behind a load balancer,
// each instance has its own cache and they won't invalidate each other's
// entries; move to a shared cache (Redis) at that point.
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    @Profile("!redis")
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                "categories", "rootCategories", "categoryChildren", "productById");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(5_000));
        return manager;
    }

    @Bean
    @Profile("redis")
    public CacheManager redisCacheManager(org.springframework.data.redis.connection.RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(java.time.Duration.ofMinutes(10))
                .disableCachingNullValues();
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withCacheConfiguration("categories", defaults)
                .withCacheConfiguration("rootCategories", defaults)
                .withCacheConfiguration("categoryChildren", defaults)
                .withCacheConfiguration("productById", defaults)
                .build();
    }
}
