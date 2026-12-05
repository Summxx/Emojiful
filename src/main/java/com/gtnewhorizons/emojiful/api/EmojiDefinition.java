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
    public String category;
    public String shortcut;
    public String alias;
    public List<String> keys;
    public List<String> strings;
    public String url;
    public String path;
    public String api;
    public String location;
    public boolean animated;

    /**
     * Accepts the field names used by the original Emojiful so existing files keep working: "category" is another name
     * for "group" and "strings" is another name for "keys".
     */
    public void normalize() {
        if (isBlank(group) && !isBlank(category)) {
            group = category.trim();
        }
        if (strings == null || strings.isEmpty()) {
            return;
        }
        if (keys == null) {
            keys = new ArrayList<>();
        }
        for (String value : strings) {
            if (!isBlank(value) && !keys.contains(value)) {
                keys.add(value);
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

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

    public void writeTo(ByteBuf buf) {
        write(buf, name);
        write(buf, group);
        write(buf, shortcut);
        write(buf, alias);
        write(buf, url);
        write(buf, path);
        write(buf, api);
        write(buf, location);
        buf.writeBoolean(animated);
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
        definition.api = read(buf);
        definition.location = read(buf);
        definition.animated = buf.readBoolean();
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
