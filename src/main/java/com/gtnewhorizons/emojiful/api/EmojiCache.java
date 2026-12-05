package com.gtnewhorizons.emojiful.api;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;

public final class EmojiCache {

    private static final Pattern SAFE_NAME = Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9._-]{0,119}");

    private EmojiCache() {}

    public static File resolve(String name, int version) {
        File directory = new File(Minecraft.getMinecraft().mcDataDir, "emojiful/cache");
        File cacheFile = new File(directory, safeFileName(name) + "-" + version);
        try {
            String directoryPath = directory.getCanonicalPath();
            if (!cacheFile.getCanonicalPath().startsWith(directoryPath)) {
                throw new IllegalArgumentException(
                        "Emoji cache path escapes the cache directory, malicious server datapack");
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IllegalStateException("Could not create the emoji cache directory");
        }
        return cacheFile;
    }

    static String safeFileName(String name) {
        if (name != null && SAFE_NAME.matcher(name).matches()) {
            return name;
        }
        return "emoji-" + sha256(name == null ? "" : name);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
