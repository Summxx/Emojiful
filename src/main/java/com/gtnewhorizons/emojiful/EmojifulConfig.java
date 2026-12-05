package com.gtnewhorizons.emojiful;

import net.minecraftforge.common.config.Configuration;

public class EmojifulConfig {

    private static final String CATEGORY_GENERAL = "general";
    private static final String CATEGORY_EMOJI_TYPES = "emoji_types";
    private static final String CATEGORY_PROFANITY_FILTER = "profanity_filter";
    private static final String CATEGORY_PACKS = "packs";

    private static boolean renderEmoji = true;
    private static boolean showEmojiSelector = true;
    private static boolean showEmojiAutocomplete = true;
    private static boolean loadResourcepack = true;
    private static boolean loadDatapack = true;
    private static boolean logSkippedEmojis = false;
    private static boolean loadGifEmojis = true;
    private static boolean profanityFilter = false;
    private static boolean profanityFilterDownload = true;
    private static String profanityFilterFile = "";
    private static String profanityFilterReplacement = ":swear:";
    private static String packIndexUrl = "";

    public static void load(Configuration config) {
        config.load();
        renderEmoji = config.getBoolean("enabled", CATEGORY_GENERAL, true, "Enable Emoji Rendering");
        showEmojiSelector = config.getBoolean(
                "emoji_selector",
                CATEGORY_GENERAL,
                true,
                "Enable Emoji Selection GUI in the chat text line");
        showEmojiAutocomplete = config.getBoolean(
                "emoji_autocomplete",
                CATEGORY_GENERAL,
                true,
                "Enable Emoji autocomplete in the chat text line");
        loadGifEmojis = config.getBoolean(
                "gifs",
                CATEGORY_GENERAL,
                true,
                "Load animated emojis, if disabled they will be a still image");
        loadResourcepack = config.getBoolean(
                "resourcepack",
                CATEGORY_EMOJI_TYPES,
                true,
                "Loads emojis defined by json files, one emoji per file, in assets/<modid>/emoji");
        loadDatapack = config
                .getBoolean("datapack", CATEGORY_EMOJI_TYPES, true, "Loads emojis defined by the server you join");
        logSkippedEmojis = config.getBoolean(
                "log_skipped",
                CATEGORY_EMOJI_TYPES,
                false,
                "Logs every emoji definition that gets skipped with the reason, so broken entries in a resource pack "
                        + "or a config file are easy to find. The number of skipped entries is always logged");
        packIndexUrl = config.getString(
                "index_url",
                CATEGORY_PACKS,
                "",
                "Optional url of a json index with more emoji packs for the Online button in the emoji menu, the packs "
                        + "that ship with the mod are listed even when this is empty. The file looks like "
                        + "{\"packs\": [{\"name\": \"Twemoji\", \"url\": \"https://example.com/twemoji.pack.json\", "
                        + "\"count\": 1835}]}");
        profanityFilter = config
                .getBoolean("enabled", CATEGORY_PROFANITY_FILTER, false, "Replace bad words with an emoji");
        profanityFilterDownload = config.getBoolean(
                "download",
                CATEGORY_PROFANITY_FILTER,
                true,
                "Download the word list from the internet. Disable it to only use config/emojiful/profanity.csv, "
                        + "then the mod makes no network call for the filter");
        profanityFilterFile = config.getString(
                "file",
                CATEGORY_PROFANITY_FILTER,
                "",
                "Path to a local word list, relative paths are resolved against the config folder, for example "
                        + "emojiful/words.txt. When this file is set it is used instead of the downloaded list");
        profanityFilterReplacement = config.getString(
                "replacement",
                CATEGORY_PROFANITY_FILTER,
                ":swear:",
                "Replacement word for the profanity filter");
        if (config.hasChanged()) {
            config.save();
        }
    }

    public static String getPackIndexUrl() {
        return packIndexUrl;
    }

    public static boolean getProfanityFilter() {
        return profanityFilter;
    }

    public static String getReplacementString() {
        return profanityFilterReplacement;
    }

    public static boolean downloadWordList() {
        return profanityFilterDownload;
    }

    public static String getWordListPath() {
        return profanityFilterFile;
    }

    public static boolean loadGifEmojis() {
        return loadGifEmojis;
    }

    public static boolean showEmojiAutocomplete() {
        return showEmojiAutocomplete;
    }

    public static boolean showEmojiSelector() {
        return showEmojiSelector;
    }

    public static boolean renderEmoji() {
        return renderEmoji;
    }

    public static boolean loadResourcepack() {
        return loadResourcepack;
    }

    public static boolean loadDatapack() {
        return loadDatapack;
    }

    public static boolean logSkippedEmojis() {
        return logSkippedEmojis;
    }
}
