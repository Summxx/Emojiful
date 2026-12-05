package com.gtnewhorizons.emojiful.render;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.api.Emoji;

public class EmojiRenderer {

    public static final int EMOJI_SIZE = 9;

    private static final Map<String, Emoji> EMOJIS = new HashMap<>();
    private static Pattern keys;

    public static void rebuildIndex() {
        EMOJIS.clear();
        for (Emoji emoji : Constants.EMOJI_LIST) {
            for (String key : emoji.keys) {
                EMOJIS.put(key.toLowerCase(Locale.ROOT), emoji);
            }
        }
        if (EMOJIS.isEmpty()) {
            keys = null;
            return;
        }
        List<String> sorted = new ArrayList<>(EMOJIS.keySet());
        sorted.sort((first, second) -> Integer.compare(second.length(), first.length()));
        keys = Pattern.compile(
                sorted.stream().map(Pattern::quote).collect(Collectors.joining("|")),
                Pattern.CASE_INSENSITIVE);
    }

    public static boolean hasEmoji(String text) {
        return keys != null && text != null && keys.matcher(text).find();
    }

    public static int[] nextMatch(String text, int from) {
        if (keys == null || text == null) {
            return null;
        }
        Matcher matcher = keys.matcher(text);
        if (!matcher.find(from)) {
            return null;
        }
        return new int[] { matcher.start(), matcher.end() };
    }

    public static Emoji getEmoji(String token) {
        return EMOJIS.get(token.toLowerCase(Locale.ROOT));
    }

    public static List<String> findSuggestions(String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> suggestions = new ArrayList<>();
        for (String token : EMOJIS.keySet()) {
            if (token.length() > lower.length() && token.startsWith(lower)) {
                suggestions.add(token);
            }
        }
        Collections.sort(suggestions);
        if (suggestions.size() > 8) {
            return new ArrayList<>(suggestions.subList(0, 8));
        }
        return suggestions;
    }

    public static int getStringWidth(FontRenderer font, String text) {
        int width = 0;
        boolean bold = false;
        for (int i = 0; i < text.length(); i++) {
            int[] match = nextMatch(text, i);
            if (match != null && match[0] == i) {
                width += EMOJI_SIZE;
                i = match[1] - 1;
                continue;
            }
            char c = text.charAt(i);
            int charWidth = font.getCharWidth(c);
            if (charWidth < 0 && i < text.length() - 1) {
                ++i;
                c = text.charAt(i);
                if (c == 'l' || c == 'L') {
                    bold = true;
                } else if (c == 'r' || c == 'R') {
                    bold = false;
                }
                charWidth = 0;
            }
            width += charWidth;
            if (bold && charWidth > 0) {
                ++width;
            }
        }
        return width;
    }

    public static void drawEmoji(Emoji emoji, float x, float y, boolean shadow) {
        ResourceLocation texture = emoji.getResourceLocationForBinding();
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (shadow) {
            GL11.glColor4f(0.25F, 0.25F, 0.25F, 1.0F);
        } else {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + EMOJI_SIZE, 0.0D, 0.0D, 1.0D);
        tessellator.addVertexWithUV(x + EMOJI_SIZE, y + EMOJI_SIZE, 0.0D, 1.0D, 1.0D);
        tessellator.addVertexWithUV(x + EMOJI_SIZE, y, 0.0D, 1.0D, 0.0D);
        tessellator.addVertexWithUV(x, y, 0.0D, 0.0D, 0.0D);
        tessellator.draw();
        GL11.glPopAttrib();
    }
}
