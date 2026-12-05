package com.gtnewhorizons.emojiful.api;

public class EmojiFromDiscord extends Emoji {

    public String id;
    public boolean animated;

    @Override
    public String getUrl() {
        return "https://cdn.discordapp.com/emojis/" + id + (animated ? ".gif" : ".png");
    }
}
