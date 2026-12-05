package com.gtnewhorizons.emojiful.api;

public class EmojiFromGithub extends Emoji {

    public static final String ASSETS_URL = "https://raw.githubusercontent.com/InnovativeOnlineIndustries/emojiful-assets/master/";

    public String location;

    @Override
    public String getUrl() {
        if (location != null && !location.isEmpty()) {
            return ASSETS_URL + location;
        }
        return super.getUrl();
    }
}
