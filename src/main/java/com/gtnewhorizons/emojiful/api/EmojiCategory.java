package com.gtnewhorizons.emojiful.api;

import java.util.Objects;

public class EmojiCategory {

    private final String name;
    private final boolean worldBased;

    public EmojiCategory(String name, boolean worldBased) {
        this.name = name;
        this.worldBased = worldBased;
    }

    public String name() {
        return name;
    }

    public boolean worldBased() {
        return worldBased;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof EmojiCategory)) {
            return false;
        }
        EmojiCategory category = (EmojiCategory) object;
        return worldBased == category.worldBased && name.equals(category.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, worldBased);
    }
}
