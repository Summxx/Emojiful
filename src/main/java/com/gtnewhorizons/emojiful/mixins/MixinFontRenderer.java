package com.gtnewhorizons.emojiful.mixins;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;

@Mixin(FontRenderer.class)
public abstract class MixinFontRenderer {

    @Shadow
    private float posX;

    @Shadow
    private float posY;

    @Shadow
    private void renderStringAtPos(String text, boolean shadow) {}

    @Inject(method = "getStringWidth", at = @At("HEAD"), cancellable = true)
    private void emojiful$getStringWidth(String text, CallbackInfoReturnable<Integer> cir) {
        if (!EmojifulConfig.renderEmoji() || !EmojiRenderer.hasEmoji(text)) {
            return;
        }
        cir.setReturnValue(EmojiRenderer.getStringWidth((FontRenderer) (Object) this, text));
    }

    @Inject(method = "renderStringAtPos", at = @At("HEAD"), cancellable = true)
    private void emojiful$renderStringAtPos(String text, boolean shadow, CallbackInfo ci) {
        if (!EmojifulConfig.renderEmoji() || !EmojiRenderer.hasEmoji(text)) {
            return;
        }
        int from = 0;
        while (true) {
            int[] match = EmojiRenderer.nextMatch(text, from);
            if (match == null) {
                break;
            }
            if (match[0] > from) {
                this.renderStringAtPos(text.substring(from, match[0]), shadow);
            }
            Emoji emoji = EmojiRenderer.getEmoji(text.substring(match[0], match[1]));
            EmojiRenderer.drawEmoji(emoji, this.posX, this.posY, shadow);
            this.posX += EmojiRenderer.EMOJI_SIZE;
            from = match[1];
        }
        if (from < text.length()) {
            this.renderStringAtPos(text.substring(from), shadow);
        }
        ci.cancel();
    }
}
