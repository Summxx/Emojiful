package com.gtnewhorizons.emojiful.api;

public class EmojiFromEmojidb extends Emoji {

    public static final String SITE_URL = "https://emojidb.org/";

    @Override
    public String getUrl() {
        return SITE_URL + name + "-emojis";
    }
}
