package com.gtnewhorizons.emojiful;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

import com.esotericsoftware.yamlbeans.YamlReader;
import com.google.gson.JsonElement;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.api.EmojiCategory;
import com.gtnewhorizons.emojiful.api.EmojiFromGithub;
import com.gtnewhorizons.emojiful.api.EmojiFromTwitmoji;
import com.gtnewhorizons.emojiful.network.PacketEmojiSync;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;
import com.gtnewhorizons.emojiful.util.EmojifulUtil;
import com.gtnewhorizons.emojiful.util.ProfanityFilter;

public class ClientEmojiHandler {

    public static final List<EmojiCategory> CATEGORIES = new ArrayList<>();
    public static List<String> ALL_EMOJIS = new ArrayList<>();
    public static HashMap<EmojiCategory, List<Emoji[]>> SORTED_EMOJIS_FOR_SELECTION = new LinkedHashMap<>();
    public static List<Emoji> EMOJI_WITH_TEXTS = new ArrayList<>();
    public static final List<Emoji> SERVER_EMOJIS = new ArrayList<>();
    public static int lineAmount;

    public static void setup() {
        preInitEmojis();
        indexEmojis();
        Constants.LOG.info("Loaded " + Constants.EMOJI_LIST.size() + " emojis");
    }

    public static void indexEmojis() {
        lineAmount = 0;
        ALL_EMOJIS = Constants.EMOJI_LIST.stream().map(emoji -> emoji.strings).flatMap(Collection::stream)
                .collect(Collectors.toList());
        SORTED_EMOJIS_FOR_SELECTION = new LinkedHashMap<>();
        for (EmojiCategory category : CATEGORIES) {
            ++lineAmount;
            Emoji[] array = new Emoji[9];
            int i = 0;
            for (Emoji emoji : Constants.EMOJI_MAP.getOrDefault(category.name(), new ArrayList<>())) {
                array[i] = emoji;
                ++i;
                if (i >= array.length) {
                    SORTED_EMOJIS_FOR_SELECTION.computeIfAbsent(category, s -> new ArrayList<>()).add(array);
                    array = new Emoji[9];
                    i = 0;
                    ++lineAmount;
                }
            }
            if (i > 0) {
                SORTED_EMOJIS_FOR_SELECTION.computeIfAbsent(category, s -> new ArrayList<>()).add(array);
                ++lineAmount;
            }
        }
        EmojiRenderer.rebuildIndex();
    }

    public static void addServerEmojis(List<PacketEmojiSync.EmojiEntry> entries) {
        removeServerEmojis();
        for (PacketEmojiSync.EmojiEntry entry : entries) {
            if (entry.name == null || entry.strings.isEmpty()) {
                continue;
            }
            EmojiFromGithub emoji = new EmojiFromGithub();
            emoji.name = entry.name;
            emoji.url = entry.url;
            emoji.strings.addAll(entry.strings);
            emoji.worldBased = true;
            String category = entry.category == null ? "Server" : entry.category;
            if (CATEGORIES.stream().noneMatch(c -> c.name().equals(category))) {
                CATEGORIES.add(0, new EmojiCategory(category, true));
            }
            Constants.EMOJI_MAP.computeIfAbsent(category, s -> new ArrayList<>()).add(emoji);
            Constants.EMOJI_LIST.add(emoji);
            SERVER_EMOJIS.add(emoji);
        }
        indexEmojis();
        Constants.LOG.info("Loaded " + SERVER_EMOJIS.size() + " emojis from the server");
    }

    public static void clearServerEmojis() {
        removeServerEmojis();
        indexEmojis();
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
        CATEGORIES.removeIf(category -> category.worldBased() && !Constants.EMOJI_MAP.containsKey(category.name()));
    }

    private static void preInitEmojis() {
        CATEGORIES.addAll(
                Arrays.asList(
                        "Smileys & Emotion",
                        "Animals & Nature",
                        "Food & Drink",
                        "Activities",
                        "Travel & Places",
                        "Objects",
                        "Symbols",
                        "Flags").stream().map(s -> new EmojiCategory(s, false)).collect(Collectors.toList()));
        if (EmojifulConfig.loadCustom()) {
            loadCustomEmojis();
        }
        if (EmojifulConfig.loadTwemoji()) {
            loadTwemojis();
        }
        if (EmojifulConfig.getProfanityFilter()) {
            ProfanityFilter.loadConfigs();
        }
    }

    @SuppressWarnings("unchecked")
    private static void loadCustomEmojis() {
        try {
            YamlReader reader = new YamlReader(
                    new StringReader(
                            EmojifulUtil.readStringFromURL(
                                    "https://raw.githubusercontent.com/InnovativeOnlineIndustries/emojiful-assets/master/Categories.yml")));
            ArrayList<String> categories = (ArrayList<String>) reader.read();
            for (String category : categories) {
                CATEGORIES.add(0, new EmojiCategory(category.replace(".yml", ""), false));
                List<Emoji> emojis = EmojifulUtil.readCategory(category);
                Constants.EMOJI_LIST.addAll(emojis);
                Constants.EMOJI_MAP.put(category.replace(".yml", ""), emojis);
            }
        } catch (Exception e) {
            Constants.error = true;
            Constants.LOG.error("An exception was caught whilst loading custom emojis", e);
        }
    }

    public static void loadTwemojis() {
        try {
            for (JsonElement element : EmojifulUtil
                    .readJsonFromUrl("https://raw.githubusercontent.com/iamcal/emoji-data/master/emoji.json")
                    .getAsJsonArray()) {
                if (element.getAsJsonObject().get("has_img_twitter").getAsBoolean()) {
                    EmojiFromTwitmoji emoji = new EmojiFromTwitmoji();
                    emoji.name = element.getAsJsonObject().get("short_name").getAsString();
                    emoji.location = element.getAsJsonObject().get("image").getAsString();
                    emoji.sort = element.getAsJsonObject().get("sort_order").getAsInt();
                    element.getAsJsonObject().get("short_names").getAsJsonArray()
                            .forEach(jsonElement -> emoji.strings.add(":" + jsonElement.getAsString() + ":"));
                    if (emoji.strings.contains(":face_with_symbols_on_mouth:")) {
                        emoji.strings.add(":swear:");
                    }
                    if (!element.getAsJsonObject().get("texts").isJsonNull()) {
                        element.getAsJsonObject().get("texts").getAsJsonArray()
                                .forEach(jsonElement -> emoji.texts.add(jsonElement.getAsString()));
                    }
                    Constants.EMOJI_MAP.computeIfAbsent(
                            element.getAsJsonObject().get("category").getAsString(),
                            s -> new ArrayList<>()).add(emoji);
                    Constants.EMOJI_LIST.add(emoji);
                    if (!emoji.texts.isEmpty()) {
                        EMOJI_WITH_TEXTS.add(emoji);
                    }
                }
            }
            EMOJI_WITH_TEXTS.sort(Comparator.comparingInt(o -> o.sort));
            Constants.EMOJI_MAP.values().forEach(emojis -> emojis.sort(Comparator.comparingInt(o -> o.sort)));
        } catch (Exception e) {
            Constants.error = true;
            Constants.LOG.error("Emojiful found an error while loading", e);
        }
    }
}
