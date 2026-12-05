package com.gtnewhorizons.emojiful.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketEmojiSync implements IMessage {

    private List<EmojiEntry> entries = new ArrayList<>();

    public PacketEmojiSync() {}

    public PacketEmojiSync(List<EmojiEntry> entries) {
        this.entries = entries;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int size = buf.readInt();
        this.entries = new ArrayList<>(size);
        for (int i = 0; i < size; ++i) {
            EmojiEntry entry = new EmojiEntry();
            entry.name = ByteBufUtils.readUTF8String(buf);
            entry.category = ByteBufUtils.readUTF8String(buf);
            entry.url = ByteBufUtils.readUTF8String(buf);
            int strings = buf.readInt();
            for (int j = 0; j < strings; ++j) {
                entry.strings.add(ByteBufUtils.readUTF8String(buf));
            }
            this.entries.add(entry);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entries.size());
        for (EmojiEntry entry : this.entries) {
            ByteBufUtils.writeUTF8String(buf, entry.name);
            ByteBufUtils.writeUTF8String(buf, entry.category);
            ByteBufUtils.writeUTF8String(buf, entry.url);
            buf.writeInt(entry.strings.size());
            for (String string : entry.strings) {
                ByteBufUtils.writeUTF8String(buf, string);
            }
        }
    }

    public List<EmojiEntry> getEntries() {
        return this.entries;
    }

    public static class EmojiEntry {

        public String name;
        public String category;
        public String url;
        public List<String> strings = new ArrayList<>();
    }

    public static class Handler implements IMessageHandler<PacketEmojiSync, IMessage> {

        @Override
        public IMessage onMessage(PacketEmojiSync message, MessageContext ctx) {
            final List<EmojiEntry> entries = message.getEntries();
            Minecraft.getMinecraft().func_152344_a(() -> ClientEmojiHandler.addServerEmojis(entries));
            return null;
        }
    }
}
