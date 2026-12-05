package com.gtnewhorizons.emojiful.api;

import java.util.Objects;

public class EmojiCategory {

    private final String name;

    public EmojiCategory(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof EmojiCategory)) {
            return false;
        }
        return name.equals(((EmojiCategory) object).name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }
}
