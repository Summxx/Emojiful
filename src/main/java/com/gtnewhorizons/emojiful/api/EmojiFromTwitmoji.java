package com.gtnewhorizons.emojiful.api;

public class EmojiFromTwitmoji extends Emoji {

    public static final String ASSETS_URL = "https://raw.githubusercontent.com/iamcal/emoji-data/master/img-twitter-64/";

    @Override
    public String getUrl() {
        return ASSETS_URL + name + ".png";
    }
}
