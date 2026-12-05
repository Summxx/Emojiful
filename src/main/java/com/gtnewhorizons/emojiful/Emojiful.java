package com.gtnewhorizons.emojiful;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@Mod(
        modid = Constants.MOD_ID,
        name = Constants.MOD_NAME,
        version = Tags.VERSION,
        acceptedMinecraftVersions = "[1.7.10]")
public class Emojiful {

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EmojifulConfig.load(new Configuration(event.getSuggestedConfigurationFile()));
    }

    @EventHandler
    @SideOnly(Side.CLIENT)
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new ClientHandler());
        ClientEmojiHandler.setup();
    }
}
