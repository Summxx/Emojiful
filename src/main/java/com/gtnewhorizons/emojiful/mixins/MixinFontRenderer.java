package com.gtnewhorizons.emojiful.mixins;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;

@Mixin(value = FontRenderer.class, priority = 2000)
public abstract class MixinFontRenderer {

    /**
     * The ink of a text line sits at y .. y + 6, centring the 9px emoji on it means lifting it by 1.5px.
     */
    private static final float EMOJI_Y_OFFSET = -1.5F;

    private static boolean emojiful$rendering;

    @Shadow
    protected abstract int renderString(String text, int x, int y, int color, boolean dropShadow);

    @Shadow
    public abstract int drawString(String text, int x, int y, int color, boolean dropShadow);

    @Inject(method = "getStringWidth", at = @At("HEAD"), cancellable = true)
    private void emojiful$getStringWidth(String text, CallbackInfoReturnable<Integer> cir) {
        if (!EmojifulConfig.renderEmoji() || !EmojiRenderer.hasEmoji(text)) {
            return;
        }
        cir.setReturnValue(EmojiRenderer.getStringWidth((FontRenderer) (Object) this, text));
    }

    @Inject(method = "drawString(Ljava/lang/String;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void emojiful$drawString(String text, int x, int y, int color, boolean dropShadow,
            CallbackInfoReturnable<Integer> cir) {
        if (emojiful$rendering || !EmojifulConfig.renderEmoji() || !EmojiRenderer.hasEmoji(text)) {
            return;
        }
        emojiful$rendering = true;
        try {
            cir.setReturnValue(emojiful$draw(text, x, y, color, dropShadow));
        } finally {
            emojiful$rendering = false;
        }
    }

    @Inject(method = "renderString", at = @At("HEAD"), cancellable = true)
    private void emojiful$renderString(String text, int x, int y, int color, boolean dropShadow,
            CallbackInfoReturnable<Integer> cir) {
        if (emojiful$rendering || !EmojifulConfig.renderEmoji() || !EmojiRenderer.hasEmoji(text)) {
            return;
        }
        emojiful$rendering = true;
        try {
            cir.setReturnValue(emojiful$draw(text, x, y, color, dropShadow));
        } finally {
            emojiful$rendering = false;
        }
    }

    private int emojiful$draw(String text, int x, int y, int color, boolean dropShadow) {
        int cursor = x;
        int from = 0;
        while (true) {
            int[] match = EmojiRenderer.nextMatch(text, from);
            if (match == null) {
                break;
            }
            if (match[0] > from) {
                cursor = this.drawString(text.substring(from, match[0]), cursor, y, color, dropShadow);
            }
            Emoji emoji = EmojiRenderer.getEmoji(text.substring(match[0], match[1]));
            if (emoji == null) {
                cursor = this.drawString(text.substring(match[0], match[1]), cursor, y, color, dropShadow);
            } else {
                if (dropShadow) {
                    EmojiRenderer
                            .drawEmoji(emoji, cursor + 1, y + EMOJI_Y_OFFSET + 1, EmojiRenderer.EMOJI_SIZE, 0xFF3F3F3F);
                }
                EmojiRenderer.drawEmoji(emoji, cursor, y + EMOJI_Y_OFFSET, EmojiRenderer.EMOJI_SIZE, color);
                cursor += EmojiRenderer.EMOJI_SIZE;
            }
            from = match[1];
        }
        if (from < text.length()) {
            cursor = this.drawString(text.substring(from), cursor, y, color, dropShadow);
        }
        return cursor;
    }
}
