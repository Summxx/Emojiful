package com.gtnewhorizons.emojiful.api;

public class EmojiFromGtnh extends Emoji {

    public static final String ASSETS_URL = "https://raw.githubusercontent.com/GTNewHorizons/emojiful-assets/master/assets/";

    @Override
    public String getUrl() {
        return ASSETS_URL + name + ".png";
    }
}
