package com.gtnewhorizons.emojiful.util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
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
 * Downloads emoji packs. The index file is a json document like
 *
 * <pre>
 * {"packs": [{"name": "Twemoji", "url": "https://example.com/twemoji.pack.json", "count": 1835}]}
 * </pre>
 */
public final class EmojiPacks {

    private static final Gson GSON = new Gson();
    private static final TypeToken<Map<String, EmojiDefinition>> PACK_TYPE = new TypeToken<Map<String, EmojiDefinition>>() {};

    private EmojiPacks() {}

    public static class Pack {

        public String name;
        public String url;
        public int count;
    }

    private static class Index {

        private List<Pack> packs;
    }

    public static File directory() {
        return new File(Minecraft.getMinecraft().mcDataDir, "config/emojiful/packs");
    }

    public static File installedFile(Pack pack) {
        return new File(directory(), safeName(pack.name) + ".pack.json");
    }

    public static boolean hasIndex() {
        String url = EmojifulConfig.getPackIndexUrl();
        return url != null && !url.trim().isEmpty();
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
        if (packs.isEmpty()) {
            throw new IOException("The pack index at " + url + " lists no packs");
        }
        return packs;
    }

    /**
     * Downloads a pack into the config folder and makes sure it is a readable pack before it is stored.
     */
    public static File install(Pack pack) throws IOException {
        String json = download(pack.url.trim());
        Map<String, EmojiDefinition> definitions = GSON.fromJson(json, PACK_TYPE.getType());
        if (definitions == null || definitions.isEmpty()) {
            throw new IOException("The pack " + pack.name + " has no emoji definitions");
        }
        File directory = directory();
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create " + directory);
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
        Constants.LOG.info("Downloaded the emoji pack " + pack.name + " with " + definitions.size() + " emojis");
        return target;
    }

    private static String download(String url) throws IOException {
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
            try (InputStream stream = connection.getInputStream()) {
                return IOUtils.toString(stream, "UTF-8");
            }
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String safeName(String name) {
        String cleaned = name == null ? "pack" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        return cleaned.isEmpty() ? "pack" : cleaned;
    }
}
