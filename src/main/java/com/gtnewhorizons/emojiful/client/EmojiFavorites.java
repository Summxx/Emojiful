package com.gtnewhorizons.emojiful.client;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;

import org.apache.commons.io.FileUtils;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.api.Emoji;

/**
 * Client side list of favourite emojis, stored as one emoji name per line.
 */
public final class EmojiFavorites {

    private static final Set<String> NAMES = new LinkedHashSet<>();
    private static File file;

    private EmojiFavorites() {}

    public static void load() {
        NAMES.clear();
        file = new File(Minecraft.getMinecraft().mcDataDir, "config/emojiful/favorites.txt");
        if (!file.isFile()) {
            return;
        }
        try {
            for (String line : FileUtils.readLines(file, "UTF-8")) {
                String name = line.trim();
                if (!name.isEmpty() && !name.startsWith("#")) {
                    NAMES.add(name);
                }
            }
        } catch (IOException e) {
            Constants.LOG.warn("Could not read the emoji favorites from " + file, e);
        }
    }

    public static boolean contains(Emoji emoji) {
        return emoji != null && emoji.name != null && NAMES.contains(emoji.name);
    }

    public static boolean toggle(Emoji emoji) {
        if (emoji == null || emoji.name == null) {
            return false;
        }
        boolean added;
        if (NAMES.contains(emoji.name)) {
            NAMES.remove(emoji.name);
            added = false;
        } else {
            NAMES.add(emoji.name);
            added = true;
        }
        save();
        return added;
    }

    private static void save() {
        if (file == null) {
            file = new File(Minecraft.getMinecraft().mcDataDir, "config/emojiful/favorites.txt");
        }
        try {
            FileUtils.writeLines(file, "UTF-8", NAMES);
        } catch (IOException e) {
            Constants.LOG.warn("Could not save the emoji favorites to " + file, e);
        }
    }
}
