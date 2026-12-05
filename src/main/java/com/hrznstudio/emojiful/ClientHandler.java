package com.hrznstudio.emojiful;

import com.hrznstudio.emojiful.gui.EmojifulBedChatScreen;
import com.hrznstudio.emojiful.gui.EmojifulChatScreen;
import com.hrznstudio.emojiful.util.EmojifulUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.client.event.ScreenEvent;


public class ClientHandler {

    public static void onRecipesUpdated(final RecipesUpdatedEvent event) {
        EmojifulUtil.onRecipesUpdated(event.getRecipeManager());
    }

    public static void hijackScreen(final ScreenEvent.Opening event) {
        final Screen newScreen = event.getNewScreen();
        if (newScreen instanceof EmojifulChatScreen || newScreen instanceof EmojifulBedChatScreen){
            return;
        }
        if (event.getNewScreen() instanceof InBedChatScreen){
            event.setCanceled(true);
            Minecraft.getInstance().setScreen(new EmojifulBedChatScreen());
        }
        else if (event.getNewScreen() instanceof ChatScreen chatScreen) {
            event.setCanceled(true);
            Minecraft.getInstance().setScreen(new EmojifulChatScreen(chatScreen.initial));
        }
    }
}
