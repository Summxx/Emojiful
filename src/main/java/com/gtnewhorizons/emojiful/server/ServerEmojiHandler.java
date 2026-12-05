package com.gtnewhorizons.emojiful.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.Emojiful;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.network.PacketEmojiSync;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

public class ServerEmojiHandler {

    private static final List<PacketEmojiSync.EmojiEntry> ENTRIES = new ArrayList<>();

    public static void load(File file) {
        ENTRIES.clear();
        if (!file.isFile()) {
            Constants.LOG.info("No server emoji file found at {}", file.getAbsolutePath());
            return;
        }
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<List<PacketEmojiSync.EmojiEntry>>() {}.getType();
            List<PacketEmojiSync.EmojiEntry> entries = new Gson().fromJson(reader, type);
            if (entries != null) {
                ENTRIES.addAll(entries);
            }
            Constants.LOG.info("Loaded {} server emojis from {}", ENTRIES.size(), file.getAbsolutePath());
        } catch (Exception e) {
            Constants.LOG.error("Could not read the server emoji file at " + file.getAbsolutePath(), e);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!EmojifulConfig.loadDatapack() || ENTRIES.isEmpty() || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        Emojiful.NETWORK.sendTo(new PacketEmojiSync(ENTRIES), (EntityPlayerMP) event.player);
    }
}
