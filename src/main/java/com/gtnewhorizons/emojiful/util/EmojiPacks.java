package com.gtnewhorizons.emojiful.util;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.EmojiDefinition;

/**
 * The emoji packs that can be added in the pack browser. Packs either ship inside the mod (listed in
 * {@code assets/emojiful/packs/index.json}) or come from the optional remote index that is configured with
 * {@code packs.index_url}. Added packs are copied into {@code config/emojiful/packs} and loaded from there.
 */
public final class EmojiPacks {

    public static final String PACK_SUFFIX = ".pack.json";

    private static final Gson GSON = new Gson();
    private static final TypeToken<Map<String, EmojiDefinition>> PACK_TYPE = new TypeToken<Map<String, EmojiDefinition>>() {};
    private static final String BUNDLED_INDEX = "assets/emojiful/packs/index.json";

    private EmojiPacks() {}

    /**
     * Reports how much of a pack is already read while it is installed.
     */
    public interface Progress {

        /**
         * @param done  bytes that were read, or definitions that were parsed
         * @param total the expected number, 0 when the size is not known
         */
        void update(long done, long total);
    }

    public static class Pack {

        public String name;
        public String url;
        public String resource;
        public String file;
        public int count;
    }

    private static class Index {

        private List<Pack> packs;
    }

    public static File directory() {
        return new File(Minecraft.getMinecraft().mcDataDir, "config/emojiful/packs");
    }

    public static File installedFile(Pack pack) {
        String file = pack.file == null || pack.file.trim().isEmpty() ? safeName(pack.name) + PACK_SUFFIX
                : pack.file.trim();
        return new File(directory(), file);
    }

    public static boolean hasIndex() {
        String url = EmojifulConfig.getPackIndexUrl();
        return url != null && !url.trim().isEmpty();
    }

    /**
     * @return the packs that ship with the mod, they are only used after they were added in the browser
     */
    public static List<Pack> bundled() {
        List<Pack> packs = new ArrayList<>();
        try (InputStream stream = EmojiPacks.class.getClassLoader().getResourceAsStream(BUNDLED_INDEX)) {
            if (stream == null) {
                return packs;
            }
            Index index = GSON.fromJson(IOUtils.toString(stream, "UTF-8"), Index.class);
            if (index == null || index.packs == null) {
                return packs;
            }
            for (Pack pack : index.packs) {
                if (pack != null && pack.resource != null && !pack.resource.trim().isEmpty()) {
                    packs.add(pack);
                }
            }
        } catch (Exception e) {
            Constants.LOG.warn("Could not read the bundled emoji pack index", e);
        }
        return packs;
    }

    public static List<Pack> fetchIndex() throws IOException {
        String url = EmojifulConfig.getPackIndexUrl();
        if (url == null || url.trim().isEmpty()) {
            throw new IOException("No pack index url set, add packs.index_url in config/emojiful.cfg");
        }
        Index index = GSON.fromJson(download(url.trim()), Index.class);
        List<Pack> packs = new ArrayList<>();
        if (index != null && index.packs != null) {
            for (Pack pack : index.packs) {
                if (pack == null || pack.url == null || pack.url.trim().isEmpty()) {
                    continue;
                }
                if (pack.name == null || pack.name.trim().isEmpty()) {
                    pack.name = "pack";
                }
                packs.add(pack);
            }
        }
        return packs;
    }

    /**
     * Copies a bundled pack into the config folder or downloads a remote one, then makes sure it is a readable pack
     * before it is stored.
     */
    public static File install(Pack pack) throws IOException {
        return install(pack, null);
    }

    public static File install(Pack pack, Progress progress) throws IOException {
        String json = pack.resource != null && !pack.resource.trim().isEmpty()
                ? readResource(pack.resource.trim(), progress)
                : download(pack.url.trim(), progress);
        Map<String, EmojiDefinition> definitions = GSON.fromJson(json, PACK_TYPE.getType());
        if (definitions == null || definitions.isEmpty()) {
            throw new IOException("The pack " + pack.name + " has no emoji definitions");
        }
        File directory = directory();
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create " + directory);
        }
        if (progress != null) {
            progress.update(definitions.size(), definitions.size());
        }
        File target = installedFile(pack);
        File temporary = new File(directory, target.getName() + ".tmp");
        FileUtils.writeStringToFile(temporary, json, "UTF-8");
        if (target.isFile() && !target.delete()) {
            throw new IOException("Could not replace " + target);
        }
        if (!temporary.renameTo(target)) {
            throw new IOException("Could not store " + target);
        }
        Constants.LOG.info("Added the emoji pack " + pack.name + " with " + definitions.size() + " emojis");
        return target;
    }

    /**
     * Removes a pack that was added before, so the browser can toggle it off again.
     */
    public static void uninstall(Pack pack) throws IOException {
        File target = installedFile(pack);
        if (!target.isFile()) {
            return;
        }
        if (!target.delete()) {
            throw new IOException("Could not delete " + target);
        }
        Constants.LOG.info("Removed the emoji pack " + pack.name);
    }

    private static String readResource(String path, Progress progress) throws IOException {
        URL url = EmojiPacks.class.getClassLoader().getResource(path);
        if (url == null) {
            throw new IOException("Missing the bundled pack " + path);
        }
        URLConnection connection = url.openConnection();
        long total = connection.getContentLengthLong();
        try (InputStream stream = connection.getInputStream()) {
            return readStream(stream, total, progress);
        }
    }

    private static String download(String url) throws IOException {
        return download(url, null);
    }

    private static String download(String url, Progress progress) throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection(Minecraft.getMinecraft().getProxy());
            connection.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setDoInput(true);
            connection.connect();
            if (connection.getResponseCode() / 100 != 2) {
                throw new IOException("Unexpected response " + connection.getResponseCode() + " for " + url);
            }
            long total = connection.getContentLengthLong();
            try (InputStream stream = connection.getInputStream()) {
                return readStream(stream, total, progress);
            }
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Reads the pack in small chunks so the browser can show how much of it already arrived.
     */
    private static String readStream(InputStream stream, long total, Progress progress) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        long done = 0;
        int read;
        while ((read = stream.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
            done += read;
            if (progress != null) {
                progress.update(done, total);
            }
        }
        return buffer.toString("UTF-8");
    }

    private static String safeName(String name) {
        String cleaned = name == null ? "pack" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        return cleaned.isEmpty() ? "pack" : cleaned;
    }
}
