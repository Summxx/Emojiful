package com.gtnewhorizons.emojiful.client;

import net.minecraft.client.gui.GuiSleepMP;

/**
 * Keeps the "leave bed" button of the vanilla bed chat while adding the emoji overlay on top of it.
 */
public class EmojifulSleepGui extends GuiSleepMP {

    private final EmojiChatOverlay overlay = new EmojiChatOverlay(this);

    public EmojifulSleepGui() {
        super();
    }

    @Override
    public void initGui() {
        super.initGui();
        this.overlay.init(this.inputField, this.fontRendererObj);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.overlay.updateScreen();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (this.overlay.keyTyped(typedChar, keyCode)) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        if (this.overlay.handleMouseInput()) {
            return;
        }
        super.handleMouseInput();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (this.overlay.mouseClicked(mouseX, mouseY, mouseButton)) {
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.overlay.drawScreen(mouseX, mouseY);
    }

    @Override
    public void onGuiClosed() {
        this.overlay.onGuiClosed();
        super.onGuiClosed();
    }
}
