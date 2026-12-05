package com.gtnewhorizons.emojiful;

import net.minecraftforge.common.config.Configuration;

public class EmojifulConfig {

    private static final String CATEGORY_GENERAL = "general";
    private static final String CATEGORY_EMOJI_TYPES = "emoji_types";
    private static final String CATEGORY_PROFANITY_FILTER = "profanity_filter";

    private static boolean renderEmoji = true;
    private static boolean showEmojiSelector = true;
    private static boolean showEmojiAutocomplete = true;
    private static boolean loadTwemoji = true;
    private static boolean loadCustom = true;
    private static boolean loadDatapack = true;
    private static boolean loadGifEmojis = true;
    private static boolean shortEmojiReplacement = true;
    private static boolean profanityFilter = false;
    private static String profanityFilterReplacement = ":swear:";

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
        shortEmojiReplacement = config.getBoolean(
                "short_emoji_replacement",
                CATEGORY_GENERAL,
                true,
                "Replace short versions of emoji like :) into :smile: so they can be rendered as emoji");
        loadTwemoji = config.getBoolean(
                "twemoji",
                CATEGORY_EMOJI_TYPES,
                true,
                "Loads Twemojis used in sites like Twitter and Discord");
        loadCustom = config
                .getBoolean("custom", CATEGORY_EMOJI_TYPES, true, "Loads custom emojis provided by Emojiful");
        loadDatapack = config.getBoolean(
                "datapack",
                CATEGORY_EMOJI_TYPES,
                true,
                "Loads datapack emojis provided by the server you join");
        profanityFilter = config
                .getBoolean("enabled", CATEGORY_PROFANITY_FILTER, false, "Replace bad words with an emoji");
        profanityFilterReplacement = config.getString(
                "replacement",
                CATEGORY_PROFANITY_FILTER,
                ":swear:",
                "Replacement word for the profanity filter");
        if (config.hasChanged()) {
            config.save();
        }
    }

    public static boolean getProfanityFilter() {
        return profanityFilter;
    }

    public static String getReplacementString() {
        return profanityFilterReplacement;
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

    public static boolean shortEmojiReplacement() {
        return shortEmojiReplacement;
    }

    public static boolean loadTwemoji() {
        return loadTwemoji;
    }

    public static boolean loadCustom() {
        return loadCustom;
    }

    public static boolean loadDatapack() {
        return loadDatapack;
    }
}
