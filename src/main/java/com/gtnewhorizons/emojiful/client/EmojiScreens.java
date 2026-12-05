package com.gtnewhorizons.emojiful.client;

import com.cleanroommc.modularui.ModularUIConfig;

/**
 * ModularUI draws its debug overlay in dev environments, which covers the text of the emoji screens. Both screens turn
 * it off while they are open and restore the previous setting once the last one is closed, so switching between the
 * emoji menu and the pack browser keeps working.
 */
final class EmojiScreens {

    private static int depth;
    private static boolean debugBefore;

    private EmojiScreens() {}

    static void enter() {
        if (depth++ == 0) {
            debugBefore = ModularUIConfig.guiDebugMode;
        }
        ModularUIConfig.guiDebugMode = false;
    }

    static void leave() {
        if (depth == 0) {
            return;
        }
        if (--depth == 0) {
            ModularUIConfig.guiDebugMode = debugBefore;
        }
    }
}
