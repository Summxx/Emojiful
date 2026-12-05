package com.gtnewhorizons.emojiful.api;

public class EmojiFromEmojipedia extends Emoji {

    public static final String ASSETS_URL = "https://cdn.emojidex.com/emoji/px32/";

    @Override
    public String getUrl() {
        return ASSETS_URL + name + ".png";
    }
}
