package com.gtnewhorizons.emojiful;

import java.io.File;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.gtnewhorizons.emojiful.client.CommandEmojiful;
import com.gtnewhorizons.emojiful.client.EmojiPrefetch;
import com.gtnewhorizons.emojiful.network.PacketEmojiSync;
import com.gtnewhorizons.emojiful.server.ServerEmojiHandler;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

@Mod(
        modid = Constants.MOD_ID,
        name = Constants.MOD_NAME,
        version = Tags.VERSION,
        acceptedMinecraftVersions = "[1.7.10]")
public class Emojiful {

    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(Constants.MOD_ID);

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EmojifulConfig.load(new Configuration(event.getSuggestedConfigurationFile()));
        NETWORK.registerMessage(PacketEmojiSync.Handler.class, PacketEmojiSync.class, 0, Side.CLIENT);
        ServerEmojiHandler.load(new File(event.getModConfigurationDirectory(), "emojiful"));
        FMLCommonHandler.instance().bus().register(new ServerEmojiHandler());
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new ClientHandler());
            FMLCommonHandler.instance().bus().register(new ClientHandler());
            ClientCommandHandler.instance.registerCommand(new CommandEmojiful());
            ClientHandler.registerKeyBindings();
            ClientEmojiHandler.setup();
            EmojiPrefetch.loadMissing();
        }
    }
}
