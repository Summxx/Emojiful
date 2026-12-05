package com.gtnewhorizons.emojiful;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import com.google.gson.Gson;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.api.EmojiCategory;
import com.gtnewhorizons.emojiful.api.EmojiDefinition;
import com.gtnewhorizons.emojiful.api.EmojiProvider;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;
import com.gtnewhorizons.emojiful.util.ProfanityFilter;

public class ClientEmojiHandler {

    public static final String DEFAULT_GROUP = "General";
    public static final List<EmojiCategory> CATEGORIES = new ArrayList<>();
    public static final List<Emoji> SERVER_EMOJIS = new ArrayList<>();

    private static final List<EmojiCategory> SERVER_CATEGORIES = new ArrayList<>();
    private static List<EmojiDefinition> SERVER_DEFINITIONS = new ArrayList<>();
    private static int RESOURCEPACK_COUNT;
    private static int SKIPPED_COUNT;
    private static final ResourceLocation DEFINITIONS = new ResourceLocation(Constants.MOD_ID, "emojis.json");

    public static void setup() {
        if (EmojifulConfig.getProfanityFilter()) {
            ProfanityFilter.loadConfigs();
        }
        loadFromResourcePacks();
        indexEmojis();
        logSummary();
    }

    public static void indexEmojis() {
        EmojiRenderer.rebuildIndex();
    }

    public static void loadFromResourcePacks() {
        if (!EmojifulConfig.loadResourcepack()) {
            return;
        }
        int loaded = Constants.EMOJI_LIST.size();
        try {
            for (IResource resource : Minecraft.getMinecraft().getResourceManager().getAllResources(DEFINITIONS)) {
                try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                    addDefinitions(new Gson().fromJson(reader, EmojiDefinition[].class), false);
                } catch (Exception e) {
                    Constants.LOG.error("Could not read an emoji definition", e);
                }
            }
        } catch (Exception e) {
            Constants.LOG.info(
                    "No emoji definitions found, add assets/" + Constants.MOD_ID
                            + "/emojis.json to a resource pack to create emojis");
            return;
        }
        RESOURCEPACK_COUNT = Constants.EMOJI_LIST.size() - loaded;
        Constants.LOG.info("Loaded " + RESOURCEPACK_COUNT + " emojis from resource packs");
    }

    public static void addServerEmojis(List<EmojiDefinition> definitions) {
        removeServerEmojis();
        SERVER_DEFINITIONS = new ArrayList<>(definitions);
        addDefinitions(definitions.toArray(new EmojiDefinition[0]), true);
        indexEmojis();
        Constants.LOG.info("Loaded " + SERVER_EMOJIS.size() + " emojis from the server");
    }

    public static void clearServerEmojis() {
        removeServerEmojis();
        SERVER_DEFINITIONS = new ArrayList<>();
        indexEmojis();
    }

    /**
     * Drops every loaded emoji and reads the resource packs again. The definitions synced from the server are applied
     * again as well, so no reconnect is needed.
     */
    public static void reload() {
        reload(null);
    }

    /**
     * @param serverDefinitions definitions to apply as the server ones, null reuses the ones already synced
     */
    public static void reload(List<EmojiDefinition> serverDefinitions) {
        resetEmojis();
        if (EmojifulConfig.getProfanityFilter()) {
            ProfanityFilter.loadConfigs(true);
        }
        List<EmojiDefinition> definitions = serverDefinitions == null ? SERVER_DEFINITIONS : serverDefinitions;
        loadFromResourcePacks();
        if (definitions.isEmpty()) {
            indexEmojis();
        } else {
            addServerEmojis(definitions);
        }
        logSummary();
    }

    private static void resetEmojis() {
        Constants.EMOJI_LIST.clear();
        Constants.EMOJI_MAP.clear();
        CATEGORIES.clear();
        SERVER_EMOJIS.clear();
        SERVER_CATEGORIES.clear();
        RESOURCEPACK_COUNT = 0;
        SKIPPED_COUNT = 0;
    }

    private static void skip(String message) {
        ++SKIPPED_COUNT;
        if (EmojifulConfig.logSkippedEmojis()) {
            Constants.LOG.warn(message);
        }
    }

    public static void logSummary() {
        Constants.LOG.info(
                "Emojiful loaded {} emojis in {} categories; resource packs: {}, server: {}, profanity filter: {}, skipped: {}",
                Constants.EMOJI_LIST.size(),
                CATEGORIES.size(),
                EmojifulConfig.loadResourcepack() ? RESOURCEPACK_COUNT + " emojis" : "disabled",
                EmojifulConfig.loadDatapack() ? SERVER_EMOJIS.size() + " emojis" : "disabled",
                ProfanityFilter.describe(),
                SKIPPED_COUNT);
    }

    private static void addDefinitions(EmojiDefinition[] definitions, boolean worldBased) {
        if (definitions == null) {
            return;
        }
        for (EmojiDefinition definition : definitions) {
            if (definition == null) {
                skip("Skipping an empty emoji definition");
                continue;
            }
            if (definition.name == null) {
                skip("Skipping an emoji definition without a name");
                continue;
            }
            definition.normalize();
            List<String> keys = definition.resolveKeys();
            if (keys.isEmpty()) {
                skip("Skipping the emoji " + definition.name + ", it needs at least one key");
                continue;
            }
            if (find(definition.name) != null) {
                skip("Skipping the emoji " + definition.name + ", it is defined more than once");
                continue;
            }
            Emoji emoji = EmojiProvider.create(definition);
            if (emoji == null) {
                skip(
                        "Skipping the emoji " + definition.name
                                + ", unknown api "
                                + definition.api
                                + ", available are "
                                + String.join(", ", EmojiProvider.names()));
                continue;
            }
            emoji.name = definition.name;
            emoji.group = definition.group == null || definition.group.trim().isEmpty() ? DEFAULT_GROUP
                    : definition.group.trim();
            emoji.keys.addAll(keys);
            emoji.url = definition.url;
            emoji.path = definition.path;
            if (!emoji.hasSource()) {
                skip("Skipping the emoji " + definition.name + ", it needs a url, a path or an api");
                continue;
            }
            Constants.EMOJI_LIST.add(emoji);
            Constants.EMOJI_MAP.computeIfAbsent(emoji.group, name -> new ArrayList<>()).add(emoji);
            addCategory(emoji.group, worldBased);
            if (worldBased) {
                SERVER_EMOJIS.add(emoji);
            }
        }
    }

    private static Emoji find(String name) {
        for (Emoji emoji : Constants.EMOJI_LIST) {
            if (name.equals(emoji.name)) {
                return emoji;
            }
        }
        return null;
    }

    private static void addCategory(String name, boolean worldBased) {
        for (EmojiCategory category : CATEGORIES) {
            if (category.name().equals(name)) {
                return;
            }
        }
        EmojiCategory category = new EmojiCategory(name);
        if (worldBased) {
            // Categories coming from the server are shown first, like the original Emojiful does.
            CATEGORIES.add(0, category);
            SERVER_CATEGORIES.add(category);
        } else {
            CATEGORIES.add(category);
        }
    }

    private static void removeServerEmojis() {
        if (SERVER_EMOJIS.isEmpty()) {
            return;
        }
        for (Emoji emoji : SERVER_EMOJIS) {
            Constants.EMOJI_LIST.remove(emoji);
            for (List<Emoji> emojis : Constants.EMOJI_MAP.values()) {
                emojis.remove(emoji);
            }
        }
        SERVER_EMOJIS.clear();
        Constants.EMOJI_MAP.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        CATEGORIES.removeIf(
                category -> SERVER_CATEGORIES.contains(category) && !Constants.EMOJI_MAP.containsKey(category.name()));
        SERVER_CATEGORIES.clear();
    }
}
