package com.gtnewhorizons.emojiful.client;

import java.io.File;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.ClientHandler;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.server.ServerEmojiHandler;

/**
 * Client side command, it never reaches the server.
 */
public class CommandEmojiful extends CommandBase {

    @Override
    public String getCommandName() {
        return "emojiful";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/emojiful [menu|reload]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "menu", "reload") : null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            sender.addChatMessage(new ChatComponentText(describe()));
            sender.addChatMessage(new ChatComponentText(getCommandUsage(sender)));
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if ("menu".equals(action)) {
            ClientHandler.openEmojiMenu();
            return;
        }
        if (!"reload".equals(action)) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.isIntegratedServerRunning()) {
            ServerEmojiHandler.load(getServerDirectory(minecraft));
            ClientEmojiHandler.reload(ServerEmojiHandler.getDefinitions());
        } else {
            ClientEmojiHandler.reload();
        }
        sender.addChatMessage(new ChatComponentText("Reloaded " + describe()));
    }

    private static String describe() {
        return Constants.EMOJI_LIST.size() + " emojis in "
                + ClientEmojiHandler.CATEGORIES.size()
                + " categories loaded";
    }

    private static File getServerDirectory(Minecraft minecraft) {
        return new File(minecraft.mcDataDir, "config/" + Constants.MOD_ID);
    }
}
