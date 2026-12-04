package com.kimangaVictor.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kimangaVictor.config.PortfolioProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * In-memory per-client token buckets.
 *
 * <p>Single-instance only, which is fine for this deployment — the service runs as one Railway
 * container. If it is ever scaled horizontally these buckets must move to Redis.
 *
 * <p>Buckets live in bounded Caffeine caches rather than plain maps, so a stream of distinct (or
 * spoofed) client keys cannot grow memory without limit. A bucket idle for an hour has fully
 * refilled anyway, so dropping it loses nothing.
 */
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private static final Duration IDLE_EXPIRY = Duration.ofHours(1);
    private static final long MAX_CLIENTS = 10_000;

    private final PortfolioProperties properties;
    private final Cache<String, Bucket> contactBuckets = newBucketStore();
    private final Cache<String, Bucket> analyticsBuckets = newBucketStore();

    public boolean allowContact(String clientKey) {
        return contactBuckets
                .get(clientKey, k -> newBucket(properties.contact().maxPerHour(), Duration.ofHours(1)))
                .tryConsume(1);
    }

    public boolean allowAnalytics(String clientKey) {
        return analyticsBuckets
                .get(clientKey, k -> newBucket(properties.analytics().maxPerMin(), Duration.ofMinutes(1)))
                .tryConsume(1);
    }

    private static Cache<String, Bucket> newBucketStore() {
        return Caffeine.newBuilder()
                .expireAfterAccess(IDLE_EXPIRY)
                .maximumSize(MAX_CLIENTS)
                .build();
    }

    private Bucket newBucket(int capacity, Duration refillPeriod) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(capacity)
                        .refillGreedy(capacity, refillPeriod)
                        .build())
                .build();
    }

    /**
     * Best-effort client identity behind Railway's TLS-terminating proxy, where
     * {@code getRemoteAddr()} alone would collapse every visitor into one bucket.
     *
     * <p>Prefers {@code X-Real-IP}, set by the proxy. Otherwise takes the right-most
     * {@code X-Forwarded-For} entry: the proxy appends the address it actually saw, while anything
     * to the left came from the client and can be forged to dodge the rate limit.
     */
    public static String clientKey(HttpServletRequest request) {
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] hops = forwarded.split(",");
            for (int i = hops.length - 1; i >= 0; i--) {
                String hop = hops[i].trim();
                if (!hop.isEmpty()) {
                    return hop;
                }
            }
        }
        String remote = request.getRemoteAddr();
        return remote == null ? "unknown" : remote;
    }
}
