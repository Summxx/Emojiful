package com.gtnewhorizons.emojiful.mixins;

import net.minecraft.client.gui.GuiChat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Gives access to the text the vanilla chat screen was opened with, so opening the chat with "/" keeps prefilling the
 * command.
 */
@Mixin(GuiChat.class)
public interface MixinGuiChat {

    @Accessor("defaultInputFieldText")
    String emojiful$getDefaultInputFieldText();
}
