package com.gtnewhorizons.emojiful;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiSleepMP;
import net.minecraftforge.client.event.GuiOpenEvent;

import com.cleanroommc.modularui.factory.ClientGUI;
import com.gtnewhorizons.emojiful.client.EmojiMenuScreen;
import com.gtnewhorizons.emojiful.client.EmojifulChatGui;
import com.gtnewhorizons.emojiful.client.EmojifulSleepGui;
import com.gtnewhorizons.emojiful.mixins.MixinGuiChat;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientHandler {

    private static boolean openMenuNextTick;

    public static void openEmojiMenu() {
        openMenuNextTick = true;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !openMenuNextTick) {
            return;
        }
        openMenuNextTick = false;
        ClientGUI.open(new EmojiMenuScreen());
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui instanceof GuiSleepMP && !(event.gui instanceof EmojifulSleepGui)) {
            event.gui = new EmojifulSleepGui();
        } else if (event.gui instanceof GuiChat && !(event.gui instanceof EmojifulChatGui)) {
            String defaultInput = ((MixinGuiChat) event.gui).emojiful$getDefaultInputFieldText();
            event.gui = new EmojifulChatGui(defaultInput == null ? "" : defaultInput);
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ClientEmojiHandler.clearServerEmojis();
    }
}
