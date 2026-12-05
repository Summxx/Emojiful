package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiChat;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;

public class EmojifulChatGui extends GuiChat {

    private static final int CELL = 12;
    private static final int COLUMNS = 9;
    private static final int ROWS = 6;
    private static final int PANEL_WIDTH = COLUMNS * CELL + 8;
    private static final int PANEL_HEIGHT = ROWS * CELL + 8;
    private static final int MAX_SUGGESTIONS = 8;

    private boolean pickerOpen;
    private int pickerScroll;
    private List<String> suggestions = new ArrayList<>();
    private List<String> cycle;
    private int cycleIndex;
    private int cycleStart;
    private int cycleEnd;

    public EmojifulChatGui() {
        super();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode != Keyboard.KEY_TAB) {
            this.cycle = null;
        }
        if (keyCode == Keyboard.KEY_TAB && EmojifulConfig.showEmojiAutocomplete() && this.completeEmoji()) {
            return;
        }
        this.suggestions = new ArrayList<>();
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        if (this.pickerOpen && this.isOverPicker(getMouseX(), getMouseY())) {
            int scroll = Mouse.getEventDWheel();
            if (scroll != 0) {
                this.pickerScroll -= Integer.signum(scroll);
                this.clampScroll();
            }
            return;
        }
        super.handleMouseInput();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton == 0 && EmojifulConfig.showEmojiSelector() && this.isOverButton(mouseX, mouseY)) {
            this.pickerOpen = !this.pickerOpen;
            return;
        }
        if (this.pickerOpen && mouseButton == 0 && this.isOverPicker(mouseX, mouseY)) {
            Emoji emoji = this.getEmojiAt(mouseX, mouseY);
            if (emoji != null) {
                this.inputField.writeText(emoji.getShorterString());
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (EmojifulConfig.showEmojiSelector()) {
            this.drawButton(mouseX, mouseY);
            if (this.pickerOpen) {
                this.drawPicker(mouseX, mouseY);
            }
        }
        this.drawSuggestions();
    }

    private void drawButton(int mouseX, int mouseY) {
        int x = this.width - 14;
        int y = this.height - 14;
        drawRect(x, y, x + 12, y + 12, this.pickerOpen ? 0x80FFFFFF : 0x60000000);
        this.fontRendererObj.drawStringWithShadow(":)", x + 1, y + 2, 0xFFFFFF);
    }

    private void drawPicker(int mouseX, int mouseY) {
        int panelX = this.width - PANEL_WIDTH - 2;
        int panelY = this.height - 16 - PANEL_HEIGHT;
        drawRect(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xC0000000);
        List<Emoji> emojis = Constants.EMOJI_LIST;
        for (int row = 0; row < ROWS; ++row) {
            for (int column = 0; column < COLUMNS; ++column) {
                int index = (this.pickerScroll + row) * COLUMNS + column;
                if (index >= emojis.size()) {
                    return;
                }
                int x = panelX + 4 + column * CELL;
                int y = panelY + 4 + row * CELL;
                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                    drawRect(x, y, x + CELL, y + CELL, 0x60FFFFFF);
                    this.func_146283_a(Collections.singletonList(emojis.get(index).getShorterString()), mouseX, mouseY);
                }
                EmojiRenderer.drawEmoji(emojis.get(index), x + 2, y + 2, false);
            }
        }
    }

    private void drawSuggestions() {
        if (!EmojifulConfig.showEmojiAutocomplete()) {
            return;
        }
        this.updateSuggestions();
        int i = 0;
        for (String suggestion : this.suggestions) {
            if (i >= MAX_SUGGESTIONS) {
                break;
            }
            int color = i == this.cycleIndex ? 0xFFFF55 : 0xAAAAAA;
            this.fontRendererObj.drawStringWithShadow(suggestion, 4, this.height - 26 - i * 9, color);
            ++i;
        }
    }

    private void updateSuggestions() {
        if (this.cycle != null) {
            this.suggestions = this.cycle;
            return;
        }
        String text = this.inputField.getText();
        int cursor = this.inputField.getCursorPosition();
        int start = cursor;
        while (start > 0 && isTokenChar(text.charAt(start - 1))) {
            --start;
        }
        if (start == 0 || text.charAt(start - 1) != ':' || cursor - start < 1) {
            this.suggestions = new ArrayList<>();
            return;
        }
        this.suggestions = EmojiRenderer.findSuggestions(":" + text.substring(start, cursor));
    }

    private boolean completeEmoji() {
        if (this.cycle != null && this.inputField.getCursorPosition() == this.cycleEnd) {
            this.cycleIndex = (this.cycleIndex + 1) % this.cycle.size();
            this.replaceRange(this.cycle.get(this.cycleIndex));
            return true;
        }
        this.updateSuggestions();
        if (this.suggestions.isEmpty()) {
            return false;
        }
        this.cycle = this.suggestions;
        this.cycleStart = this.getTokenStart();
        this.cycleIndex = 0;
        this.replaceRange(this.cycle.get(0));
        return true;
    }

    private void replaceRange(String token) {
        this.inputField.deleteFromCursor(this.cycleStart - this.inputField.getCursorPosition());
        this.inputField.writeText(token);
        this.cycleEnd = this.cycleStart + token.length();
        this.suggestions = this.cycle;
    }

    private int getTokenStart() {
        String text = this.inputField.getText();
        int start = this.inputField.getCursorPosition();
        while (start > 0 && isTokenChar(text.charAt(start - 1))) {
            --start;
        }
        return Math.max(0, start - 1);
    }

    private static boolean isTokenChar(char character) {
        return Character.isLetterOrDigit(character) || character == '_' || character == '-' || character == '+';
    }

    private void clampScroll() {
        int rows = (Constants.EMOJI_LIST.size() + COLUMNS - 1) / COLUMNS - ROWS;
        if (this.pickerScroll > rows) {
            this.pickerScroll = rows;
        }
        if (this.pickerScroll < 0) {
            this.pickerScroll = 0;
        }
    }

    private Emoji getEmojiAt(int mouseX, int mouseY) {
        int panelX = this.width - PANEL_WIDTH - 2;
        int panelY = this.height - 16 - PANEL_HEIGHT;
        int column = (mouseX - panelX - 4) / CELL;
        int row = (mouseY - panelY - 4) / CELL;
        int index = (this.pickerScroll + row) * COLUMNS + column;
        if (index < 0 || index >= Constants.EMOJI_LIST.size()) {
            return null;
        }
        return Constants.EMOJI_LIST.get(index);
    }

    private boolean isOverPicker(int mouseX, int mouseY) {
        int panelX = this.width - PANEL_WIDTH - 2;
        int panelY = this.height - 16 - PANEL_HEIGHT;
        return mouseX >= panelX && mouseX < panelX + PANEL_WIDTH && mouseY >= panelY && mouseY < panelY + PANEL_HEIGHT;
    }

    private boolean isOverButton(int mouseX, int mouseY) {
        int x = this.width - 14;
        int y = this.height - 14;
        return mouseX >= x && mouseX < x + 12 && mouseY >= y && mouseY < y + 12;
    }

    private int getMouseX() {
        return Mouse.getX() * this.width / this.mc.displayWidth;
    }

    private int getMouseY() {
        return this.height - Mouse.getY() * this.height / this.mc.displayHeight - 1;
    }

    @Override
    public void onGuiClosed() {
        this.cycle = null;
        this.suggestions = new ArrayList<>();
        super.onGuiClosed();
    }
}
