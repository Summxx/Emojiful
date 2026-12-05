package com.gtnewhorizons.emojiful.client;

import java.util.Map;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Shows the download of the emoji images the way the material loading screen of GregTech does: one bar for everything
 * and a small bar per category, while the game keeps running.
 */
@SideOnly(Side.CLIENT)
public class EmojiLoadingScreen extends GuiScreen {

    private static final int PANEL_W = 340;
    private static final int ROW_H = 13;
    private static final int PANEL_FILL = 0xE0101010;
    private static final int PANEL_BORDER = 0xFF5A5A5A;
    private static final int BAR_BG = 0xFF2A2A2A;
    private static final int BAR_FRAME = 0xFF5A5A5A;
    private static final int ACCENT = 0xFF5EA8FF;
    private static final int TEXT = 0xFFE8E8E8;
    private static final int TEXT_MUTED = 0xFFAAAAAA;

    private final GuiScreen parent;

    private int left;
    private int top;
    private int panelHeight;

    public EmojiLoadingScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        int rows = Math.max(1, EmojiPrefetch.groupCount());
        this.panelHeight = 62 + rows * ROW_H + 34;
        this.left = (this.width - PANEL_W) / 2;
        this.top = Math.max(4, (this.height - this.panelHeight) / 2);
        this.buttonList.clear();
        this.buttonList.add(
                new GuiButton(
                        0,
                        this.width / 2 - 50,
                        this.top + this.panelHeight - 26,
                        100,
                        20,
                        I18n.format("emojiful.loading.skip")));
    }

    @Override
    public void updateScreen() {
        if (EmojiPrefetch.isFinished()) {
            close();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        Gui.drawRect(this.left, this.top, this.left + PANEL_W, this.top + this.panelHeight, PANEL_FILL);
        Gui.drawRect(this.left, this.top, this.left + PANEL_W, this.top + 1, PANEL_BORDER);
        Gui.drawRect(
                this.left,
                this.top + this.panelHeight - 1,
                this.left + PANEL_W,
                this.top + this.panelHeight,
                PANEL_BORDER);
        Gui.drawRect(this.left, this.top, this.left + 1, this.top + this.panelHeight, PANEL_BORDER);
        Gui.drawRect(this.left + PANEL_W - 1, this.top, this.left + PANEL_W, this.top + this.panelHeight, PANEL_BORDER);

        int done = EmojiPrefetch.done();
        int total = EmojiPrefetch.total();
        this.fontRendererObj
                .drawStringWithShadow(I18n.format("emojiful.loading.title"), this.left + 10, this.top + 8, TEXT);

        int barX = this.left + 10;
        int barWidth = PANEL_W - 20;
        drawBar(barX, this.top + 22, barWidth, 10, total == 0 ? 1F : done / (float) total);
        String count = I18n.format("emojiful.loading.count", done, total);
        this.fontRendererObj.drawStringWithShadow(
                count,
                barX + (barWidth - this.fontRendererObj.getStringWidth(count)) / 2,
                this.top + 23,
                TEXT);
        this.fontRendererObj.drawStringWithShadow(
                I18n.format("emojiful.loading.status", EmojiPrefetch.current()),
                barX,
                this.top + 37,
                TEXT_MUTED);

        int y = this.top + 51;
        for (Map.Entry<String, int[]> entry : EmojiPrefetch.progress().entrySet()) {
            int groupDone = entry.getValue()[0];
            int groupTotal = entry.getValue()[1];
            String label = trim(entry.getKey(), 110);
            this.fontRendererObj.drawStringWithShadow(label, barX, y + 1, groupDone >= groupTotal ? ACCENT : TEXT);
            String groupCount = groupDone + "/" + groupTotal;
            this.fontRendererObj.drawStringWithShadow(
                    groupCount,
                    this.left + PANEL_W - 12 - this.fontRendererObj.getStringWidth(groupCount),
                    y + 1,
                    TEXT_MUTED);
            drawBar(
                    barX + 118,
                    y,
                    PANEL_W - 12 - 118 - 4 - this.fontRendererObj.getStringWidth(groupCount) - 4,
                    6,
                    groupTotal == 0 ? 1F : groupDone / (float) groupTotal);
            y += ROW_H;
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        close();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void close() {
        this.mc.displayGuiScreen(this.parent);
    }

    private String trim(String text, int width) {
        String trimmed = this.fontRendererObj.trimStringToWidth(text, width);
        return trimmed.length() == text.length() ? trimmed : trimmed + "..";
    }

    private static void drawBar(int x, int y, int width, int height, float fraction) {
        if (width <= 0) {
            return;
        }
        float clamped = fraction < 0F ? 0F : Math.min(fraction, 1F);
        Gui.drawRect(x, y, x + width, y + height, BAR_BG);
        Gui.drawRect(x, y, x + (int) (width * clamped), y + height, ACCENT);
        Gui.drawRect(x, y, x + width, y + 1, BAR_FRAME);
        Gui.drawRect(x, y + height - 1, x + width, y + height, BAR_FRAME);
    }
}
