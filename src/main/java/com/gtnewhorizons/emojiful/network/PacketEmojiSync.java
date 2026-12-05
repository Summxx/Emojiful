package com.gtnewhorizons.emojiful.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.api.EmojiDefinition;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketEmojiSync implements IMessage {

    private List<EmojiDefinition> definitions = new ArrayList<>();

    public PacketEmojiSync() {}

    public PacketEmojiSync(List<EmojiDefinition> definitions) {
        this.definitions = definitions;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int size = buf.readInt();
        this.definitions = new ArrayList<>(size);
        for (int i = 0; i < size; ++i) {
            this.definitions.add(EmojiDefinition.readFrom(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.definitions.size());
        for (EmojiDefinition definition : this.definitions) {
            definition.writeTo(buf);
        }
    }

    public List<EmojiDefinition> getDefinitions() {
        return this.definitions;
    }

    public static class Handler implements IMessageHandler<PacketEmojiSync, IMessage> {

        @Override
        public IMessage onMessage(PacketEmojiSync message, MessageContext ctx) {
            final List<EmojiDefinition> definitions = message.getDefinitions();
            Minecraft.getMinecraft().func_152344_a(() -> {
                ClientEmojiHandler.addServerEmojis(definitions);
                ClientEmojiHandler.logSummary();
            });
            return null;
        }
    }
}
