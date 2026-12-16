package com.skillbridge.service.impl;

import com.skillbridge.exception.ApiException;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory sliding-window rate limiter for expensive endpoints (AI calls, code execution, auth). */
@Service
public class RateLimitService {

    private static final int MAX_TRACKED_KEYS = 20_000;

    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public void check(String key, int limit, int windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        if (buckets.size() > MAX_TRACKED_KEYS) {
            buckets.clear();
        }
        Deque<Long> timestamps = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowMs) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                long retryAfter = Math.max(1, (windowMs - (now - timestamps.peekFirst())) / 1000);
                throw ApiException.tooManyRequests("Too many requests. Please wait " + retryAfter + " second(s) and try again.");
            }
            timestamps.addLast(now);
        }
    }
}
