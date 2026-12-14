package dev.tenacity.utils.stats;

import dev.tenacity.Tenacity;
import dev.tenacity.utils.Utils;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class StatsCache implements Utils {

    public interface Callback {
        void onResult(String name, StatsResult result);
    }

    private static final int MAX_THREADS = 2;
    private static final long TTL_OK = Long.MAX_VALUE / 4;
    private static final long TTL_NO_DATA = 10_000L;
    private static final long TTL_TRANSIENT = 15_000L;
    private static final long TTL_FAILURE = 300_000L;

    private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();
    private static final AtomicInteger THREAD_IDS = new AtomicInteger();
    private static final AtomicInteger REQUEST_IDS = new AtomicInteger();
    private static final AtomicInteger REQUESTS = new AtomicInteger();
    private static final AtomicInteger HITS = new AtomicInteger();
    private static final AtomicLong GENERATION = new AtomicLong();
    private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(MAX_THREADS, MAX_THREADS, 30L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(256),
            runnable -> {
                Thread thread = new Thread(runnable, "Tenacity Stats " + THREAD_IDS.incrementAndGet());
                thread.setDaemon(true);
                thread.setPriority(Thread.MIN_PRIORITY + 1);
                return thread;
            },
            new ThreadPoolExecutor.DiscardOldestPolicy());

    private StatsCache() {
    }

    public static StatsResult peek(String name) {
        Entry entry = CACHE.get(key(name));
        return entry == null ? null : entry.result;
    }

    public static PlayerStats peekStats(String name) {
        StatsResult result = peek(name);
        return result == null ? null : result.stats;
    }

    public static void request(String name) {
        request(name, false, null);
    }

    public static void request(String name, boolean force) {
        request(name, force, null);
    }

    public static void request(String name, boolean force, Callback callback) {
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        String cacheKey = key(name);
        long now = System.currentTimeMillis();
        Entry current = CACHE.get(cacheKey);
        if (!force && current != null && current.result != null && now - current.at < ttl(current.result)) {
            HITS.incrementAndGet();
            if (callback != null) {
                dispatch(name, current.result, callback);
            }
            return;
        }

        int requestId;
        long generation;
        synchronized (StatsCache.class) {
            Entry again = CACHE.get(cacheKey);
            if (!force && again != null && again.inFlight) {
                return;
            }
            requestId = REQUEST_IDS.incrementAndGet();
            generation = GENERATION.get();
            CACHE.put(cacheKey, new Entry(again == null ? null : again.result,
                    again == null ? 0L : again.at, true, requestId));
        }

        String lookup = name;
        try {
            POOL.execute(() -> {
                REQUESTS.incrementAndGet();
                StatsResult result = StatsApi.fetch(lookup, StatsSession.apiKey.getString());
                synchronized (StatsCache.class) {
                    Entry entry = CACHE.get(cacheKey);
                    if (GENERATION.get() != generation || entry == null || !entry.inFlight || entry.requestId != requestId) {
                        return;
                    }
                    CACHE.put(cacheKey, new Entry(result, System.currentTimeMillis(), false, requestId));
                }
                if (callback != null) {
                    dispatch(lookup, result, callback);
                }
            });
        } catch (RejectedExecutionException e) {
            CACHE.remove(cacheKey);
        }
    }

    public static synchronized void clear() {
        GENERATION.incrementAndGet();
        CACHE.clear();
    }

    public static int cachedCount() {
        return CACHE.size();
    }

    public static int requestCount() {
        return REQUESTS.get();
    }

    public static int hitCount() {
        return HITS.get();
    }

    private static void dispatch(String name, StatsResult result, Callback callback) {
        mc.addScheduledTask(() -> {
            try {
                callback.onResult(name, result);
            } catch (RuntimeException e) {
                Tenacity.LOGGER.error("Stats callback failed", e);
            }
        });
    }

    private static long ttl(StatsResult result) {
        if (result == null) {
            return TTL_TRANSIENT;
        }
        if (result.isOk()) {
            return TTL_OK;
        }
        if (result.isNoData()) {
            return TTL_NO_DATA;
        }
        if (result.isTransient()) {
            return TTL_TRANSIENT;
        }
        return TTL_FAILURE;
    }

    private static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private static final class Entry {
        private final StatsResult result;
        private final long at;
        private final boolean inFlight;
        private final int requestId;

        private Entry(StatsResult result, long at, boolean inFlight, int requestId) {
            this.result = result;
            this.at = at;
            this.inFlight = inFlight;
            this.requestId = requestId;
        }
    }
}
