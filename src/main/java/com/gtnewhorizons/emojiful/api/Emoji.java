package com.gtnewhorizons.emojiful.api;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.util.EmojiUtil;

public class Emoji implements Predicate<String> {

    public static final ResourceLocation loading_texture = new ResourceLocation(
            Constants.MOD_ID,
            "textures/gui/26a0.png");
    public static final ResourceLocation noSignal_texture = new ResourceLocation(
            Constants.MOD_ID,
            "textures/gui/26d4.png");
    public static final ResourceLocation error_texture = new ResourceLocation(
            Constants.MOD_ID,
            "textures/gui/26d4.png");

    public static final AtomicInteger threadDownloadCounter = new AtomicInteger(0);

    public String name;
    public List<String> strings = new ArrayList<>();
    public List<String> texts = new ArrayList<>();
    public String location;
    public int version = 1;
    public int sort = 0;
    public boolean worldBased = false;
    public boolean deleteOldTexture;
    public List<EmojiTexture> img = new ArrayList<>();
    public List<ResourceLocation> frames = new ArrayList<>();
    public boolean finishedLoading = false;
    public boolean loadedTextures = false;
    private String shortString;
    private String regex;
    private Pattern regexPattern;
    private String textRegex;
    private Thread imageThread;
    private Thread gifLoaderThread;

    public void checkLoad() {
        if (imageThread == null && !finishedLoading) {
            loadImage();
        } else if (!loadedTextures) {
            loadedTextures = true;
        }
    }

    public ResourceLocation getResourceLocationForBinding() {
        checkLoad();
        if (deleteOldTexture) {
            for (EmojiTexture texture : img) {
                texture.deleteGlTexture();
            }
            deleteOldTexture = false;
        }
        return finishedLoading && !frames.isEmpty()
                ? frames.get((int) (System.currentTimeMillis() / 10D % frames.size()))
                : loading_texture;
    }

    @Override
    public boolean test(String s) {
        for (String text : strings) {
            if (s.equalsIgnoreCase(text)) {
                return true;
            }
        }
        return false;
    }

    public boolean worldBased() {
        return worldBased;
    }

    public String getShorterString() {
        if (shortString != null) {
            return shortString;
        }
        shortString = strings.get(0);
        for (String string : strings) {
            if (string.length() < shortString.length()) {
                shortString = string;
            }
        }
        return shortString;
    }

    public Pattern getRegex() {
        if (regexPattern != null) {
            return regexPattern;
        }
        regexPattern = Pattern.compile(getRegexString());
        return regexPattern;
    }

    public String getRegexString() {
        if (regex != null) {
            return regex;
        }
        List<String> processed = new ArrayList<>();
        for (String string : strings) {
            char last = string.toLowerCase().charAt(string.length() - 1);
            String s = string;
            if (last >= 97 && last <= 122) {
                s = string + "\\b";
            }
            char first = string.toLowerCase().charAt(0);
            if (first >= 97 && first <= 122) {
                s = "\\b" + s;
            }
            processed.add(EmojiUtil.cleanStringForRegex(s));
        }
        regex = String.join("|", processed);
        return regex;
    }

    public String getTextRegex() {
        if (textRegex != null) {
            return textRegex;
        }
        List<String> processed = new ArrayList<>();
        for (String string : texts) {
            processed.add(EmojiUtil.cleanStringForRegex(string));
        }
        textRegex = "(?<=^|\\s)(" + String.join("|", processed) + ")(?=$|\\s)";
        return textRegex;
    }

    private String safeName() {
        return name.toLowerCase().replaceAll("[^a-z0-9/._-]", "");
    }

    private void loadImage() {
        File cache = getCache();
        if (cache.isFile()) {
            if (getUrl().endsWith(".gif") && EmojifulConfig.loadGifEmojis()) {
                if (gifLoaderThread == null) {
                    this.gifLoaderThread = new Thread(
                            "Emojiful Texture Downloader #" + threadDownloadCounter.incrementAndGet()) {

                        @Override
                        public void run() {
                            try {
                                loadTextureFrames(EmojiUtil.splitGif(cache));
                            } catch (IOException e) {
                                Constants.LOG.warn("Error while loading an animated emoji", e);
                            }
                        }
                    };
                    this.gifLoaderThread.setDaemon(true);
                    this.gifLoaderThread.start();
                }
            } else {
                try {
                    registerTexture(ImageIO.read(cache), -1);
                } catch (IOException e) {
                    Constants.LOG.warn("Error while loading a cached emoji", e);
                }
            }
        } else if (this.imageThread == null) {
            loadTextureFromServer();
        }
    }

    private void registerTexture(final BufferedImage image, final int frame) {
        Minecraft.getMinecraft().func_152344_a(() -> {
            EmojiTexture texture = new EmojiTexture(image);
            ResourceLocation resourceLocation = new ResourceLocation(
                    Constants.MOD_ID,
                    "textures/emoji/" + safeName() + "_" + version + (frame < 0 ? "" : "_frame" + frame));
            Minecraft.getMinecraft().getTextureManager().loadTexture(resourceLocation, texture);
            img.add(texture);
            frames.add(resourceLocation);
            finishedLoading = true;
        });
    }

    public String getUrl() {
        return "https://raw.githubusercontent.com/InnovativeOnlineIndustries/emojiful-assets/master/" + location;
    }

    public File getCache() {
        return EmojiCache.resolve(name, version);
    }

    public void loadTextureFrames(final List<Pair<BufferedImage, Integer>> framesPair) {
        Minecraft.getMinecraft().func_152344_a(() -> {
            int i = 0;
            for (Pair<BufferedImage, Integer> frame : framesPair) {
                EmojiTexture texture = new EmojiTexture(frame.getKey());
                ResourceLocation resourceLocation = new ResourceLocation(
                        Constants.MOD_ID,
                        "textures/emoji/" + safeName() + "_" + version + "_frame" + i);
                Minecraft.getMinecraft().getTextureManager().loadTexture(resourceLocation, texture);
                img.add(texture);
                for (int j = 0; j < frame.getValue(); j++) {
                    frames.add(resourceLocation);
                }
                ++i;
            }
            finishedLoading = true;
        });
    }

    protected void loadTextureFromServer() {
        this.imageThread = new Thread("Emojiful Texture Downloader #" + threadDownloadCounter.incrementAndGet()) {

            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(getUrl())
                            .openConnection(Minecraft.getMinecraft().getProxy());
                    connection.setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
                    connection.setDoInput(true);
                    connection.setDoOutput(false);
                    connection.connect();
                    if (connection.getResponseCode() / 100 == 2) {
                        File cache = getCache();
                        FileUtils.copyInputStreamToFile(connection.getInputStream(), cache);
                        Emoji.this.finishedLoading = true;
                        loadImage();
                    } else {
                        Emoji.this.frames = new ArrayList<>();
                        Emoji.this.frames.add(noSignal_texture);
                        Emoji.this.deleteOldTexture = true;
                        Emoji.this.finishedLoading = true;
                    }
                } catch (Exception e) {
                    Constants.LOG.warn("Error while downloading an emoji", e);
                    Emoji.this.frames = new ArrayList<>();
                    Emoji.this.frames.add(error_texture);
                    Emoji.this.deleteOldTexture = true;
                    Emoji.this.finishedLoading = true;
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
