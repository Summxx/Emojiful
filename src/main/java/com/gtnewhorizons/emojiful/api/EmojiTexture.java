package com.gtnewhorizons.emojiful.api;

import java.awt.image.BufferedImage;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;

public class EmojiTexture extends AbstractTexture {

    private final BufferedImage image;

    public EmojiTexture(BufferedImage image) {
        this.image = image;
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) {
        TextureUtil.uploadTextureImageAllocate(this.getGlTextureId(), this.image, false, false);
    }
}
