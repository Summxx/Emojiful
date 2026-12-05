package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;

public class EmojifulChatGui extends GuiChat {

    private static final int CELL = 12;
    private static final int COLUMNS = 12;
    private static final int ROWS = 5;
    private static final int PANEL_WIDTH = COLUMNS * CELL + 8;
    private static final int SEARCH_HEIGHT = 10;
    private static final int TAB_HEIGHT = 10;
    private static final int MAX_SUGGESTIONS = 8;

    private boolean pickerOpen;
    private int pickerScroll;
    private int selectedTab;
    private GuiTextField searchField;
    private List<Emoji> visible = new ArrayList<>();
    private String lastQuery = "";
    private int lastTab = -1;
    private List<int[]> tabRects = new ArrayList<>();
    private int panelX;
    private int panelY;
    private int panelHeight;
    private int gridTop;
    private int searchY;

    private List<String> suggestions = new ArrayList<>();
    private List<String> cycle;
    private int cycleIndex;
    private int cycleStart;
    private int cycleEnd;

    public EmojifulChatGui() {
        super();
    }

    @Override
    public void initGui() {
        super.initGui();
        this.searchField = new GuiTextField(this.fontRendererObj, 0, 0, PANEL_WIDTH - 8, SEARCH_HEIGHT);
        this.searchField.setMaxStringLength(32);
        this.searchField.setEnableBackgroundDrawing(false);
        this.searchField.setTextColor(0xFFFFFF);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.searchField != null) {
            this.searchField.updateCursorCounter();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode != Keyboard.KEY_TAB) {
            this.cycle = null;
        }
        if (this.pickerOpen && this.searchField != null && this.searchField.isFocused()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                this.searchField.setFocused(false);
                this.inputField.setFocused(true);
                return;
            }
            if (keyCode == Keyboard.KEY_TAB) {
                return;
            }
            if (this.searchField.textboxKeyTyped(typedChar, keyCode)) {
                this.pickerScroll = 0;
                return;
            }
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
            if (this.searchField != null) {
                this.searchField.setFocused(false);
            }
            this.inputField.setFocused(true);
            return;
        }
        if (this.pickerOpen && mouseButton == 0) {
            if (this.isOverSearch(mouseX, mouseY)) {
                this.searchField.setFocused(true);
                this.searchField.mouseClicked(mouseX, mouseY, mouseButton);
                this.inputField.setFocused(false);
                return;
            }
            for (int[] rect : this.tabRects) {
                if (mouseX >= rect[0] && mouseX < rect[2] && mouseY >= rect[1] && mouseY < rect[3]) {
                    this.selectedTab = rect[4];
                    this.pickerScroll = 0;
                    this.refreshVisible();
                    return;
                }
            }
            Emoji emoji = this.getEmojiAt(mouseX, mouseY);
            if (emoji != null) {
                this.inputField.writeText(emoji.getShorterString());
                return;
            }
            if (this.isOverPicker(mouseX, mouseY)) {
                return;
            }
            if (this.searchField != null) {
                this.searchField.setFocused(false);
            }
            this.inputField.setFocused(true);
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (EmojifulConfig.showEmojiSelector()) {
            this.drawButton(mouseX, mouseY);
            if (this.pickerOpen) {
                this.computeLayout();
                this.drawPicker(mouseX, mouseY);
            }
        }
        this.drawSuggestions();
    }

    private void computeLayout() {
        this.panelX = this.width - PANEL_WIDTH - 2;
        this.tabRects = new ArrayList<>();
        int x = this.panelX + 3;
        int y = 3;
        for (int i = 0; i <= ClientEmojiHandler.CATEGORIES.size(); ++i) {
            String label = i == 0 ? "All" : abbreviate(ClientEmojiHandler.CATEGORIES.get(i - 1).name());
            int tabWidth = this.fontRendererObj.getStringWidth(label) + 4;
            if (x + tabWidth > this.panelX + PANEL_WIDTH - 3) {
                x = this.panelX + 3;
                y += TAB_HEIGHT + 1;
            }
            this.tabRects.add(new int[] { x, y, x + tabWidth, y + TAB_HEIGHT, i });
            x += tabWidth + 2;
        }
        int tabsBottom = y + TAB_HEIGHT + 2;
        this.panelHeight = tabsBottom + 3 + ROWS * CELL + 3 + SEARCH_HEIGHT + 2;
        this.panelY = this.height - 16 - this.panelHeight;
        for (int[] rect : this.tabRects) {
            rect[1] += this.panelY;
            rect[3] += this.panelY;
        }
        this.gridTop = this.panelY + tabsBottom + 3;
        this.searchY = this.gridTop + ROWS * CELL + 3;
        if (this.searchField != null) {
            this.searchField.xPosition = this.panelX + 4;
            this.searchField.yPosition = this.searchY;
        }
    }

    private static String abbreviate(String name) {
        String word = name.split(" ")[0];
        return word.length() > 9 ? word.substring(0, 9) : word;
    }

    private void drawButton(int mouseX, int mouseY) {
        int x = this.width - 14;
        int y = this.height - 14;
        drawRect(x, y, x + 12, y + 12, this.pickerOpen ? 0x80FFFFFF : 0x60000000);
        this.fontRendererObj.drawStringWithShadow(":)", x + 1, y + 2, 0xFFFFFF);
    }

    private void drawPicker(int mouseX, int mouseY) {
        drawRect(this.panelX, this.panelY, this.panelX + PANEL_WIDTH, this.panelY + this.panelHeight, 0xC0000000);
        String hoveredTab = null;
        for (int[] rect : this.tabRects) {
            boolean selected = rect[4] == this.selectedTab;
            boolean hovered = mouseX >= rect[0] && mouseX < rect[2] && mouseY >= rect[1] && mouseY < rect[3];
            String name = rect[4] == 0 ? "All" : ClientEmojiHandler.CATEGORIES.get(rect[4] - 1).name();
            if (hovered) {
                hoveredTab = name;
            }
            if (selected) {
                drawRect(rect[0], rect[1], rect[2], rect[3], 0x80FFFFFF);
            } else if (hovered) {
                drawRect(rect[0], rect[1], rect[2], rect[3], 0x40FFFFFF);
            }
            String label = abbreviate(name);
            this.fontRendererObj.drawStringWithShadow(label, rect[0] + 2, rect[1] + 1, selected ? 0x000000 : 0xFFFFFF);
        }
        this.refreshVisible();
        if (this.visible.isEmpty()) {
            String hint = this.getQuery().isEmpty() ? "No emojis" : "No emojis found";
            this.fontRendererObj.drawStringWithShadow(
                    hint,
                    this.panelX + (PANEL_WIDTH - this.fontRendererObj.getStringWidth(hint)) / 2,
                    this.gridTop + ROWS * CELL / 2 - 4,
                    0xAAAAAA);
        }
        for (int row = 0; row < ROWS; ++row) {
            for (int column = 0; column < COLUMNS; ++column) {
                int index = (this.pickerScroll + row) * COLUMNS + column;
                if (index >= this.visible.size()) {
                    continue;
                }
                int x = this.panelX + 4 + column * CELL;
                int y = this.gridTop + row * CELL;
                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                    drawRect(x, y, x + CELL, y + CELL, 0x60FFFFFF);
                    this.func_146283_a(this.tooltip(this.visible.get(index)), mouseX, mouseY);
                }
                EmojiRenderer.drawEmoji(this.visible.get(index), x + 2, y + 2, false);
            }
        }
        if (this.searchField != null) {
            drawRect(
                    this.panelX + 3,
                    this.searchY - 1,
                    this.panelX + PANEL_WIDTH - 3,
                    this.searchY + SEARCH_HEIGHT,
                    0x60000000);
            if (this.searchField.getText().isEmpty() && !this.searchField.isFocused()) {
                this.fontRendererObj.drawStringWithShadow("Search", this.panelX + 5, this.searchY + 1, 0x777777);
            }
            this.searchField.drawTextBox();
        }
        if (hoveredTab != null) {
            this.func_146283_a(Collections.singletonList(hoveredTab), mouseX, mouseY);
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

    private String getQuery() {
        return this.searchField == null ? "" : this.searchField.getText().trim().toLowerCase(Locale.ROOT);
    }

    private void refreshVisible() {
        String query = this.getQuery();
        if (query.equals(this.lastQuery) && this.selectedTab == this.lastTab) {
            return;
        }
        this.lastQuery = query;
        this.lastTab = this.selectedTab;
        List<Emoji> source;
        if (this.selectedTab == 0) {
            source = Constants.EMOJI_LIST;
        } else if (this.selectedTab <= ClientEmojiHandler.CATEGORIES.size()) {
            source = Constants.EMOJI_MAP
                    .getOrDefault(ClientEmojiHandler.CATEGORIES.get(this.selectedTab - 1).name(), new ArrayList<>());
        } else {
            source = new ArrayList<>();
        }
        this.visible = new ArrayList<>();
        for (Emoji emoji : source) {
            if (query.isEmpty() || matches(emoji, query)) {
                this.visible.add(emoji);
            }
        }
        this.clampScroll();
    }

    private static boolean matches(Emoji emoji, String query) {
        if (emoji.name != null && emoji.name.toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        for (String key : emoji.keys) {
            if (key.toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
        }
        return false;
    }

    private List<String> tooltip(Emoji emoji) {
        List<String> lines = new ArrayList<>();
        if (emoji.name != null) {
            lines.add(emoji.name);
        }
        for (String key : emoji.keys) {
            if (lines.size() > 5) {
                break;
            }
            lines.add(key);
        }
        return lines;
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
        int rows = (this.visible.size() + COLUMNS - 1) / COLUMNS - ROWS;
        if (this.pickerScroll > rows) {
            this.pickerScroll = rows;
        }
        if (this.pickerScroll < 0) {
            this.pickerScroll = 0;
        }
    }

    private Emoji getEmojiAt(int mouseX, int mouseY) {
        if (mouseY < this.gridTop || mouseY >= this.gridTop + ROWS * CELL) {
            return null;
        }
        if (mouseX < this.panelX + 4 || mouseX >= this.panelX + 4 + COLUMNS * CELL) {
            return null;
        }
        int column = (mouseX - this.panelX - 4) / CELL;
        int row = (mouseY - this.gridTop) / CELL;
        int index = (this.pickerScroll + row) * COLUMNS + column;
        if (index < 0 || index >= this.visible.size()) {
            return null;
        }
        return this.visible.get(index);
    }

    private boolean isOverSearch(int mouseX, int mouseY) {
        return mouseX >= this.searchField.xPosition && mouseX < this.searchField.xPosition + this.searchField.width
                && mouseY >= this.searchField.yPosition
                && mouseY < this.searchField.yPosition + this.searchField.height;
    }

    private boolean isOverPicker(int mouseX, int mouseY) {
        return mouseX >= this.panelX && mouseX < this.panelX + PANEL_WIDTH
                && mouseY >= this.panelY
                && mouseY < this.panelY + this.panelHeight;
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
