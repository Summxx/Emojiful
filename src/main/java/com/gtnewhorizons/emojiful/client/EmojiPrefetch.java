package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.api.Emoji;

import cpw.mods.fml.common.ProgressManager;

/**
 * Downloads the emoji images that are not in the cache yet while the loading screen of Forge is still up. The progress
 * bar of that screen shows the name of the emoji that just finished, so a fresh install shows what is going on instead
 * of looking stuck.
 */
public final class EmojiPrefetch {

    private static final int THREADS = 6;
    private static final int GIVE_UP_AFTER_FAILURES = 25;
    private static final long STEP_TIMEOUT_MS = 100L;
    private static final int STALL_TICKS = 600;
    private static final int LOGGED_FAILURES = 3;

    private EmojiPrefetch() {}

    public static void loadMissing() {
        List<Emoji> missing = collect();
        if (missing.isEmpty()) {
            return;
        }
        Constants.LOG.info("Downloading " + missing.size() + " emoji images");
        ProgressManager.ProgressBar bar = ProgressManager.push("Loading emojis", missing.size());
        BlockingQueue<String> finished = new LinkedBlockingQueue<>();
        AtomicInteger failed = new AtomicInteger();
        AtomicInteger succeeded = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS, task -> {
            Thread thread = new Thread(task, "Emojiful Emoji Download");
            thread.setDaemon(true);
            return thread;
        });
        try {
            for (Emoji emoji : missing) {
                pool.execute(() -> {
                    try {
                        emoji.downloadToCache();
                        succeeded.incrementAndGet();
                    } catch (Exception e) {
                        int count = failed.incrementAndGet();
                        if (count <= LOGGED_FAILURES) {
                            Constants.LOG.warn("Could not download the emoji " + emoji.name, e);
                        }
                    } finally {
                        finished.add(emoji.name);
                    }
                });
            }
            int done = 0;
            int idle = 0;
            while (done < missing.size()) {
                String name;
                try {
                    name = finished.poll(STEP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (name == null) {
                    if (failed.get() >= GIVE_UP_AFTER_FAILURES && succeeded.get() == 0) {
                        Constants.LOG.warn("Could not download any emoji image, skipping the rest");
                        break;
                    }
                    if (++idle >= STALL_TICKS) {
                        Constants.LOG.warn("The emoji download stalled, skipping the rest");
                        break;
                    }
                    continue;
                }
                idle = 0;
                ++done;
                bar.step(name);
            }
        } finally {
            pool.shutdownNow();
            ProgressManager.pop(bar);
        }
        Constants.LOG.info("Emoji download finished: " + succeeded.get() + " downloaded, " + failed.get() + " failed");
    }

    private static List<Emoji> collect() {
        List<Emoji> missing = new ArrayList<>();
        for (Emoji emoji : Constants.EMOJI_LIST) {
            if (emoji.needsDownload()) {
                missing.add(emoji);
            }
        }
        return missing;
    }
}
