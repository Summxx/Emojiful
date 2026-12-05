package com.gtnewhorizons.emojiful.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.player.EntityPlayerMP;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.Emojiful;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.EmojiDefinition;
import com.gtnewhorizons.emojiful.network.PacketEmojiSync;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

public class ServerEmojiHandler {

    private static final List<EmojiDefinition> DEFINITIONS = new ArrayList<>();

    public static void load(File directory) {
        DEFINITIONS.clear();
        if (!directory.isDirectory()) {
            Constants.LOG.info("No server emoji folder found at " + directory.getAbsolutePath());
            return;
        }
        File[] files = directory.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".json"));
        if (files == null || files.length == 0) {
            Constants.LOG.info("No server emoji files found in " + directory.getAbsolutePath());
            return;
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File file : files) {
            loadFile(file);
        }
        Constants.LOG.info("Loaded " + DEFINITIONS.size() + " server emojis from " + directory.getAbsolutePath());
    }

    private static void loadFile(File file) {
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            JsonElement root = new JsonParser().parse(reader);
            List<EmojiDefinition> parsed = new ArrayList<>();
            Gson gson = new Gson();
            if (root != null && root.isJsonArray()) {
                for (JsonElement element : root.getAsJsonArray()) {
                    parsed.add(gson.fromJson(element, EmojiDefinition.class));
                }
            } else if (root != null && root.isJsonObject()) {
                parsed.add(gson.fromJson(root, EmojiDefinition.class));
            }
            int added = 0;
            for (EmojiDefinition definition : parsed) {
                if (definition == null || definition.name == null) {
                    continue;
                }
                definition.normalize();
                DEFINITIONS.add(definition);
                ++added;
            }
            Constants.LOG.info("Loaded " + added + " server emojis from " + file.getName());
        } catch (Exception e) {
            Constants.LOG.error("Could not read the server emoji file at " + file.getAbsolutePath(), e);
        }
    }

    /**
     * @return the emojis read from the last load, so the client can apply them without waiting for a reconnect
     */
    public static List<EmojiDefinition> getDefinitions() {
        return new ArrayList<>(DEFINITIONS);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!EmojifulConfig.loadDatapack() || DEFINITIONS.isEmpty() || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        Emojiful.NETWORK.sendTo(new PacketEmojiSync(DEFINITIONS), (EntityPlayerMP) event.player);
    }
}
