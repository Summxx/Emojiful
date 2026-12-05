package com.gtnewhorizons.emojiful;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiSleepMP;
import net.minecraftforge.client.event.GuiOpenEvent;

import com.cleanroommc.modularui.factory.ClientGUI;
import com.gtnewhorizons.emojiful.client.EmojiLoadingScreen;
import com.gtnewhorizons.emojiful.client.EmojiMenuScreen;
import com.gtnewhorizons.emojiful.client.EmojiPackScreen;
import com.gtnewhorizons.emojiful.client.EmojiPrefetch;
import com.gtnewhorizons.emojiful.client.EmojifulChatGui;
import com.gtnewhorizons.emojiful.client.EmojifulSleepGui;
import com.gtnewhorizons.emojiful.mixins.MixinGuiChat;
import com.gtnewhorizons.emojiful.util.EmojiPacks;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientHandler {

    private static final int STARTUP_DELAY_TICKS = 20;

    private static boolean openMenuNextTick;
    private static boolean fetchingPacks;
    private static boolean startupHandled;
    private static int ticks;

    public static void openEmojiMenu() {
        openMenuNextTick = true;
    }

    /**
     * Reads the pack index in the background, then opens the browser with the result.
     */
    public static void openPackBrowser() {
        if (fetchingPacks) {
            return;
        }
        fetchingPacks = true;
        Thread thread = new Thread(() -> {
            List<EmojiPacks.Pack> packs = null;
            String error = null;
            try {
                packs = EmojiPacks.fetchIndex();
            } catch (Exception e) {
                Constants.LOG.warn("Could not read the emoji pack index", e);
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final List<EmojiPacks.Pack> result = packs;
            final String message = error;
            Minecraft.getMinecraft().func_152344_a(() -> {
                fetchingPacks = false;
                ClientGUI.open(new EmojiPackScreen(result, message));
            });
        }, "Emojiful Pack Index");
        thread.setDaemon(true);
        thread.start();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (openMenuNextTick) {
            openMenuNextTick = false;
            ClientGUI.open(new EmojiMenuScreen());
        }
        ++ticks;
        if (startupHandled || ticks < STARTUP_DELAY_TICKS) {
            return;
        }
        if (minecraft.theWorld != null) {
            // The player got into a world before a menu was up, the emojis are streamed in on demand instead.
            startupHandled = true;
            return;
        }
        if (minecraft.currentScreen == null) {
            return;
        }
        startupHandled = true;
        if (!EmojiPrefetch.isEmpty()) {
            EmojiPrefetch.start();
            minecraft.displayGuiScreen(new EmojiLoadingScreen(minecraft.currentScreen));
        }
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
