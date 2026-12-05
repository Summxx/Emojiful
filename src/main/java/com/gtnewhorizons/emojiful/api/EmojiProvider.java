package com.gtnewhorizons.emojiful.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class EmojiProvider {

    public static final String GITHUB = "github";
    public static final String DISCORD = "discord";
    public static final String GTNH = "gtnh";
    public static final String TWEMOJI = "twemoji";
    public static final String EMOJIPEDIA = "emojipedia";
    public static final String EMOJIDB = "emojidb";

    private static final List<String> NAMES = Arrays.asList(GITHUB, DISCORD, GTNH, TWEMOJI, EMOJIPEDIA, EMOJIDB);

    private EmojiProvider() {}

    public static Emoji create(EmojiDefinition definition) {
        if (definition.api == null || definition.api.trim().isEmpty()) {
            return new Emoji();
        }
        switch (definition.api.trim().toLowerCase(Locale.ROOT)) {
            case GITHUB:
                return new EmojiFromGithub();
            case DISCORD:
                return new EmojiFromDiscord();
            case GTNH:
                return new EmojiFromGtnh();
            case TWEMOJI:
                return new EmojiFromTwitmoji();
            case EMOJIPEDIA:
                return new EmojiFromEmojipedia();
            case EMOJIDB:
                return new EmojiFromEmojidb();
            default:
                return null;
        }
    }

    public static List<String> names() {
        return new ArrayList<>(NAMES);
    }
}
