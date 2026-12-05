package com.gtnewhorizons.emojiful.mixins;

import net.minecraft.client.gui.GuiChat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.util.ProfanityFilter;

/**
 * Runs every message sent from a chat screen through the profanity filter. Commands are left alone.
 */
@Mixin(GuiChat.class)
public abstract class MixinGuiChatSend {

    @ModifyVariable(method = "func_146403_a", at = @At("HEAD"), argsOnly = true)
    private String emojiful$filterProfanity(String message) {
        if (!EmojifulConfig.getProfanityFilter() || message == null || message.startsWith("/")) {
            return message;
        }
        return ProfanityFilter.filterText(message);
    }
}
