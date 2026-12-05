package com.gtnewhorizons.emojiful.api;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;

public class EmojiDefinition {

    public String name;
    public String group;
    public String shortcut;
    public String alias;
    public List<String> keys;
    public String url;
    public String path;

    public List<String> resolveKeys() {
        Set<String> resolved = new LinkedHashSet<>();
        add(resolved, shortcut);
        add(resolved, alias);
        if (name != null && !name.trim().isEmpty()) {
            resolved.add(":" + name.trim() + ":");
        }
        if (keys != null) {
            for (String key : keys) {
                add(resolved, key);
            }
        }
        return new ArrayList<>(resolved);
    }

    public String resolveSource() {
        if (url != null && !url.trim().isEmpty()) {
            return url.trim();
        }
        if (path != null && !path.trim().isEmpty()) {
            return path.trim();
        }
        return null;
    }

    public void writeTo(ByteBuf buf) {
        write(buf, name);
        write(buf, group);
        write(buf, shortcut);
        write(buf, alias);
        write(buf, url);
        write(buf, path);
        buf.writeInt(keys == null ? 0 : keys.size());
        if (keys != null) {
            for (String key : keys) {
                write(buf, key);
            }
        }
    }

    public static EmojiDefinition readFrom(ByteBuf buf) {
        EmojiDefinition definition = new EmojiDefinition();
        definition.name = read(buf);
        definition.group = read(buf);
        definition.shortcut = read(buf);
        definition.alias = read(buf);
        definition.url = read(buf);
        definition.path = read(buf);
        int size = buf.readInt();
        definition.keys = new ArrayList<>(size);
        for (int i = 0; i < size; ++i) {
            definition.keys.add(read(buf));
        }
        return definition;
    }

    private static void write(ByteBuf buf, String value) {
        ByteBufUtils.writeUTF8String(buf, value == null ? "" : value);
    }

    private static String read(ByteBuf buf) {
        String value = ByteBufUtils.readUTF8String(buf);
        return value == null || value.isEmpty() ? null : value;
    }

    private static void add(Set<String> target, String key) {
        if (key != null && !key.trim().isEmpty()) {
            target.add(key.trim());
        }
    }
}
