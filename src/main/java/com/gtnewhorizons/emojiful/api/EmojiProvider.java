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
        Emoji emoji;
        if (definition.api == null || definition.api.trim().isEmpty()) {
            emoji = new Emoji();
        } else {
            switch (definition.api.trim().toLowerCase(Locale.ROOT)) {
                case GITHUB:
                    emoji = new EmojiFromGithub();
                    break;
                case DISCORD:
                    emoji = new EmojiFromDiscord();
                    break;
                case GTNH:
                    emoji = new EmojiFromGtnh();
                    break;
                case TWEMOJI:
                    emoji = new EmojiFromTwitmoji();
                    break;
                case EMOJIPEDIA:
                    emoji = new EmojiFromEmojipedia();
                    break;
                case EMOJIDB:
                    emoji = new EmojiFromEmojidb();
                    break;
                default:
                    return null;
            }
        }
        if (emoji instanceof EmojiFromGithub) {
            ((EmojiFromGithub) emoji).location = definition.location;
        } else if (emoji instanceof EmojiFromDiscord) {
            ((EmojiFromDiscord) emoji).animated = definition.animated;
        }
        return emoji;
    }

    public static List<String> names() {
        return new ArrayList<>(NAMES);
    }
}
