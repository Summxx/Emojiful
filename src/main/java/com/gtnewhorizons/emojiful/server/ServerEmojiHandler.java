package com.gtnewhorizons.emojiful.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.google.gson.Gson;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.Emojiful;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.EmojiDefinition;
import com.gtnewhorizons.emojiful.network.PacketEmojiSync;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

public class ServerEmojiHandler {

    private static final List<EmojiDefinition> DEFINITIONS = new ArrayList<>();

    public static void load(File file) {
        DEFINITIONS.clear();
        if (!file.isFile()) {
            Constants.LOG.info("No server emoji file found at " + file.getAbsolutePath());
            return;
        }
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            EmojiDefinition[] definitions = new Gson().fromJson(reader, EmojiDefinition[].class);
            if (definitions != null) {
                DEFINITIONS.addAll(Arrays.asList(definitions));
            }
            Constants.LOG.info("Loaded " + DEFINITIONS.size() + " server emojis from " + file.getAbsolutePath());
        } catch (Exception e) {
            Constants.LOG.error("Could not read the server emoji file at " + file.getAbsolutePath(), e);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!EmojifulConfig.loadDatapack() || DEFINITIONS.isEmpty() || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        Emojiful.NETWORK.sendTo(new PacketEmojiSync(DEFINITIONS), (EntityPlayerMP) event.player);
    }
}
