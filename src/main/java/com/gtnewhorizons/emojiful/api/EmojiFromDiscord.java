package com.gtnewhorizons.emojiful.api;

public class EmojiFromDiscord extends Emoji {

    public static final String ASSETS_URL = "https://cdn.discordapp.com/emojis/";

    public boolean animated;

    @Override
    public String getUrl() {
        return ASSETS_URL + name + (animated ? ".gif" : ".png");
    }
}
