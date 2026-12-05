package com.gtnewhorizons.emojiful.api;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import com.gtnewhorizons.emojiful.Constants;

public class EmojiFromEmojipedia extends Emoji {

    public EmojiTexture img;
    public ResourceLocation resourceLocation = loading_texture;

    @Override
    public void checkLoad() {
        if (img != null) {
            return;
        }
        img = new EmojiTexture(getCache(), "https://cdn.emojidex.com/emoji/px32/" + location + ".png");
        resourceLocation = new ResourceLocation(
                Constants.MOD_ID,
                "textures/emoji/" + location.toLowerCase() + "_" + version);
        Minecraft.getMinecraft().getTextureManager().loadTexture(resourceLocation, img);
    }

    @Override
    public ResourceLocation getResourceLocationForBinding() {
        checkLoad();
        if (img.failed) {
            if (deleteOldTexture) {
                img.deleteGlTexture();
                deleteOldTexture = false;
            }
            return error_texture;
        }
        return resourceLocation;
    }
}
