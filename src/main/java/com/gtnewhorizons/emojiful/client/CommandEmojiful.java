package com.gtnewhorizons.emojiful.client;

import java.io.File;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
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
        return "/emojiful reload";
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "reload") : null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !"reload".equalsIgnoreCase(args[0])) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.isIntegratedServerRunning()) {
            ServerEmojiHandler.load(getServerDirectory(minecraft));
            ClientEmojiHandler.reload(ServerEmojiHandler.getDefinitions());
        } else {
            ClientEmojiHandler.reload();
        }
        sender.addChatMessage(
                new ChatComponentText(
                        "Reloaded " + Constants.EMOJI_LIST.size()
                                + " emojis in "
                                + ClientEmojiHandler.CATEGORIES.size()
                                + " categories"));
    }

    private static File getServerDirectory(Minecraft minecraft) {
        return new File(minecraft.mcDataDir, "config/" + Constants.MOD_ID);
    }
}
