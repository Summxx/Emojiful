package com.gtnewhorizons.emojiful.api;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;

import org.apache.commons.io.FileUtils;

import com.gtnewhorizons.emojiful.Constants;

public class EmojiTexture extends AbstractTexture {

    private final BufferedImage image;
    private final File cacheFile;
    private final String imageUrl;
    private Thread imageThread;
    public boolean failed;

    public EmojiTexture(BufferedImage image) {
        this.image = image;
        this.cacheFile = null;
        this.imageUrl = null;
    }

    public EmojiTexture(File cacheFile, String imageUrl) {
        this.image = null;
        this.cacheFile = cacheFile;
        this.imageUrl = imageUrl;
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) {
        BufferedImage cached = this.image;
        if (cached == null && this.cacheFile != null && this.cacheFile.isFile()) {
            try {
                cached = ImageIO.read(this.cacheFile);
            } catch (IOException e) {
                Constants.LOG.warn("Error while reading a cached emoji texture", e);
            }
        }
        if (cached != null) {
            upload(cached);
        } else {
            loadTextureFromServer();
        }
    }

    private void upload(BufferedImage loaded) {
        TextureUtil.uploadTextureImageAllocate(this.getGlTextureId(), loaded, false, false);
    }

    private void loadTextureFromServer() {
        if (this.imageThread != null) {
            return;
        }
        this.imageThread = new Thread("Emojiful Texture Downloader #" + Emoji.threadDownloadCounter.incrementAndGet()) {

            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(EmojiTexture.this.imageUrl)
                            .openConnection(Minecraft.getMinecraft().getProxy());
                    connection.setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
                    connection.setDoInput(true);
                    connection.setDoOutput(false);
                    connection.connect();
                    if (connection.getResponseCode() / 100 != 2) {
                        EmojiTexture.this.failed = true;
                        return;
                    }
                    if (EmojiTexture.this.cacheFile != null) {
                        FileUtils.copyInputStreamToFile(connection.getInputStream(), EmojiTexture.this.cacheFile);
                    }
                    final BufferedImage loaded = ImageIO.read(EmojiTexture.this.cacheFile);
                    if (loaded == null) {
                        EmojiTexture.this.failed = true;
                        return;
                    }
                    Minecraft.getMinecraft().func_152344_a(() -> EmojiTexture.this.upload(loaded));
                } catch (Exception e) {
                    Constants.LOG.warn("Error while downloading an emoji texture", e);
                    EmojiTexture.this.failed = true;
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        };
        this.imageThread.setDaemon(true);
        this.imageThread.start();
    }
}
