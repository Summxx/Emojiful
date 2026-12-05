package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.api.Emoji;

/**
 * Downloads the images of the shipped emoji packs into the local cache. The work runs on its own small thread pool and
 * only exposes counters, so a progress screen can show it without blocking the game thread.
 */
public final class EmojiPrefetch {

    private static final int THREADS = 6;
    private static final int LOGGED_FAILURES = 3;

    private static final List<Emoji> PENDING = new ArrayList<>();
    private static final Map<String, AtomicInteger> GROUP_DONE = new ConcurrentHashMap<>();
    private static final Map<String, Integer> GROUP_TOTAL = new LinkedHashMap<>();
    private static final AtomicInteger DONE = new AtomicInteger();
    private static final AtomicInteger FAILED = new AtomicInteger();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(THREADS, task -> {
        Thread thread = new Thread(task, "Emojiful Emoji Download");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile String current = "";
    private static volatile boolean started;

    private EmojiPrefetch() {}

    /**
     * Collects every emoji that is not in the cache yet.
     *
     * @return the number of emojis that need to be downloaded
     */
    public static int prepare() {
        PENDING.clear();
        GROUP_DONE.clear();
        GROUP_TOTAL.clear();
        DONE.set(0);
        FAILED.set(0);
        started = false;
        current = "";
        for (Emoji emoji : Constants.EMOJI_LIST) {
            if (!emoji.needsDownload()) {
                continue;
            }
            PENDING.add(emoji);
            String group = emoji.group == null ? ClientEmojiHandler.DEFAULT_GROUP : emoji.group;
            GROUP_TOTAL.merge(group, 1, Integer::sum);
            GROUP_DONE.computeIfAbsent(group, key -> new AtomicInteger());
        }
        return PENDING.size();
    }

    public static void start() {
        if (started || PENDING.isEmpty()) {
            return;
        }
        started = true;
        for (Emoji emoji : PENDING) {
            POOL.execute(() -> download(emoji));
        }
    }

    private static void download(Emoji emoji) {
        current = emoji.name;
        try {
            emoji.downloadToCache();
        } catch (Exception e) {
            int failures = FAILED.incrementAndGet();
            if (failures <= LOGGED_FAILURES) {
                Constants.LOG.warn("Could not download the emoji " + emoji.name, e);
            }
        }
        AtomicInteger group = GROUP_DONE.get(emoji.group == null ? ClientEmojiHandler.DEFAULT_GROUP : emoji.group);
        if (group != null) {
            group.incrementAndGet();
        }
        DONE.incrementAndGet();
    }

    public static boolean isEmpty() {
        return PENDING.isEmpty();
    }

    public static int total() {
        return PENDING.size();
    }

    public static int done() {
        return DONE.get();
    }

    public static int failed() {
        return FAILED.get();
    }

    public static boolean isFinished() {
        return started && DONE.get() >= PENDING.size();
    }

    public static String current() {
        return current == null || current.isEmpty() ? "-" : current;
    }

    public static int groupCount() {
        return GROUP_TOTAL.size();
    }

    public static Map<String, int[]> progress() {
        Map<String, int[]> progress = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : GROUP_TOTAL.entrySet()) {
            AtomicInteger done = GROUP_DONE.get(entry.getKey());
            progress.put(entry.getKey(), new int[] { done == null ? 0 : done.get(), entry.getValue() });
        }
        return progress;
    }
}
