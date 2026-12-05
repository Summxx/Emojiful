package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.EmojifulConfig;
import com.gtnewhorizons.emojiful.api.Emoji;
import com.gtnewhorizons.emojiful.render.EmojiRenderer;

/**
 * Emoji selection popup, search field and autocomplete drawn on top of a chat screen. Shared by {@link EmojifulChatGui}
 * and {@link EmojifulSleepGui} so both the normal chat and the bed chat get the same features.
 */
public class EmojiChatOverlay {

    private static final int CELL = 12;
    private static final int COLUMNS = 12;
    private static final int ROWS = 5;
    private static final int PANEL_WIDTH = COLUMNS * CELL + 8;
    private static final int SEARCH_HEIGHT = 10;
    private static final int TAB_HEIGHT = 10;
    private static final int MAX_SUGGESTIONS = 8;

    private final GuiScreen screen;

    private GuiTextField inputField;
    private FontRenderer fontRenderer;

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

    public EmojiChatOverlay(GuiScreen screen) {
        this.screen = screen;
    }

    public void init(GuiTextField inputField, FontRenderer fontRenderer) {
        this.inputField = inputField;
        this.fontRenderer = fontRenderer;
        this.searchField = new GuiTextField(fontRenderer, 0, 0, PANEL_WIDTH - 8, SEARCH_HEIGHT);
        this.searchField.setMaxStringLength(32);
        this.searchField.setEnableBackgroundDrawing(false);
        this.searchField.setTextColor(0xFFFFFF);
    }

    public void updateScreen() {
        if (this.searchField != null) {
            this.searchField.updateCursorCounter();
        }
    }

    /**
     * @return true when the key was consumed by the overlay
     */
    public boolean keyTyped(char typedChar, int keyCode) {
        if (keyCode != Keyboard.KEY_TAB) {
            this.cycle = null;
        }
        if (this.pickerOpen && this.searchField != null && this.searchField.isFocused()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                this.searchField.setFocused(false);
                this.inputField.setFocused(true);
                return true;
            }
            if (keyCode == Keyboard.KEY_TAB) {
                return true;
            }
            if (this.searchField.textboxKeyTyped(typedChar, keyCode)) {
                this.pickerScroll = 0;
                return true;
            }
        }
        if (keyCode == Keyboard.KEY_TAB && EmojifulConfig.showEmojiAutocomplete() && this.completeEmoji()) {
            return true;
        }
        this.suggestions = new ArrayList<>();
        return false;
    }

    /**
     * @return true when the mouse event was consumed by the overlay
     */
    public boolean handleMouseInput() {
        if (!this.pickerOpen) {
            return false;
        }
        int mouseX = this.getMouseX();
        int mouseY = this.getMouseY();
        if (this.isOverPicker(mouseX, mouseY)) {
            int scroll = Mouse.getEventDWheel();
            if (scroll != 0) {
                this.pickerScroll -= Integer.signum(scroll);
                this.clampScroll();
            }
            return true;
        }
        return false;
    }

    /**
     * @return true when the click was consumed by the overlay
     */
    public boolean mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton == 0 && EmojifulConfig.showEmojiSelector() && this.isOverButton(mouseX, mouseY)) {
            this.pickerOpen = !this.pickerOpen;
            if (this.searchField != null) {
                this.searchField.setFocused(false);
            }
            this.inputField.setFocused(true);
            return true;
        }
        if (!this.pickerOpen || mouseButton != 0) {
            return false;
        }
        if (this.isOverSearch(mouseX, mouseY)) {
            this.searchField.setFocused(true);
            this.searchField.mouseClicked(mouseX, mouseY, mouseButton);
            this.inputField.setFocused(false);
            return true;
        }
        for (int[] rect : this.tabRects) {
            if (mouseX >= rect[0] && mouseX < rect[2] && mouseY >= rect[1] && mouseY < rect[3]) {
                this.selectedTab = rect[4];
                this.pickerScroll = 0;
                this.refreshVisible();
                return true;
            }
        }
        Emoji emoji = this.getEmojiAt(mouseX, mouseY);
        if (emoji != null) {
            this.inputField.writeText(emoji.getShorterString());
            return true;
        }
        if (this.isOverPicker(mouseX, mouseY)) {
            return true;
        }
        if (this.searchField != null) {
            this.searchField.setFocused(false);
        }
        this.inputField.setFocused(true);
        return false;
    }

    public void drawScreen(int mouseX, int mouseY) {
        if (EmojifulConfig.showEmojiSelector()) {
            this.drawButton();
            if (this.pickerOpen) {
                this.computeLayout();
                this.drawPicker(mouseX, mouseY);
            }
        }
        this.drawSuggestions();
    }

    public void onGuiClosed() {
        this.cycle = null;
        this.suggestions = new ArrayList<>();
    }

    private void computeLayout() {
        this.panelX = this.screen.width - PANEL_WIDTH - 2;
        this.tabRects = new ArrayList<>();
        int x = this.panelX + 3;
        int y = 3;
        for (int i = 0; i <= ClientEmojiHandler.CATEGORIES.size(); ++i) {
            String label = i == 0 ? "All" : abbreviate(ClientEmojiHandler.CATEGORIES.get(i - 1).name());
            int tabWidth = this.fontRenderer.getStringWidth(label) + 4;
            if (x + tabWidth > this.panelX + PANEL_WIDTH - 3) {
                x = this.panelX + 3;
                y += TAB_HEIGHT + 1;
            }
            this.tabRects.add(new int[] { x, y, x + tabWidth, y + TAB_HEIGHT, i });
            x += tabWidth + 2;
        }
        int tabsBottom = y + TAB_HEIGHT + 2;
        this.panelHeight = tabsBottom + 3 + ROWS * CELL + 3 + SEARCH_HEIGHT + 2;
        this.panelY = this.screen.height - 16 - this.panelHeight;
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

    private void drawButton() {
        int x = this.screen.width - 14;
        int y = this.screen.height - 14;
        Gui.drawRect(x, y, x + 12, y + 12, this.pickerOpen ? 0x80FFFFFF : 0x60000000);
        this.fontRenderer.drawStringWithShadow(":)", x + 1, y + 2, 0xFFFFFF);
    }

    private void drawPicker(int mouseX, int mouseY) {
        Gui.drawRect(this.panelX, this.panelY, this.panelX + PANEL_WIDTH, this.panelY + this.panelHeight, 0xC0000000);
        String hoveredTab = null;
        for (int[] rect : this.tabRects) {
            boolean selected = rect[4] == this.selectedTab;
            boolean hovered = mouseX >= rect[0] && mouseX < rect[2] && mouseY >= rect[1] && mouseY < rect[3];
            String name = rect[4] == 0 ? "All" : ClientEmojiHandler.CATEGORIES.get(rect[4] - 1).name();
            if (hovered) {
                hoveredTab = name;
            }
            if (selected) {
                Gui.drawRect(rect[0], rect[1], rect[2], rect[3], 0x80FFFFFF);
            } else if (hovered) {
                Gui.drawRect(rect[0], rect[1], rect[2], rect[3], 0x40FFFFFF);
            }
            String label = abbreviate(name);
            this.fontRenderer.drawStringWithShadow(label, rect[0] + 2, rect[1] + 1, selected ? 0x000000 : 0xFFFFFF);
        }
        this.refreshVisible();
        if (this.visible.isEmpty()) {
            String hint = this.getQuery().isEmpty() ? "No emojis" : "No emojis found";
            this.fontRenderer.drawStringWithShadow(
                    hint,
                    this.panelX + (PANEL_WIDTH - this.fontRenderer.getStringWidth(hint)) / 2,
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
                    Gui.drawRect(x, y, x + CELL, y + CELL, 0x60FFFFFF);
                    this.drawTooltip(this.tooltip(this.visible.get(index)), mouseX, mouseY);
                }
                EmojiRenderer.drawEmoji(this.visible.get(index), x + 2, y + 2, false);
            }
        }
        if (this.searchField != null) {
            Gui.drawRect(
                    this.panelX + 3,
                    this.searchY - 1,
                    this.panelX + PANEL_WIDTH - 3,
                    this.searchY + SEARCH_HEIGHT,
                    0x60000000);
            if (this.searchField.getText().isEmpty() && !this.searchField.isFocused()) {
                this.fontRenderer.drawStringWithShadow("Search", this.panelX + 5, this.searchY + 1, 0x777777);
            }
            this.searchField.drawTextBox();
        }
        if (hoveredTab != null) {
            this.drawTooltip(Collections.singletonList(hoveredTab), mouseX, mouseY);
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
            Emoji emoji = EmojiRenderer.getEmoji(suggestion);
            if (emoji == null) {
                continue;
            }
            int y = this.screen.height - 26 - i * 9;
            if (i == this.cycleIndex) {
                Gui.drawRect(2, y - 1, EmojiRenderer.EMOJI_SIZE + 5, y + EmojiRenderer.EMOJI_SIZE, 0x60FFFFFF);
            }
            EmojiRenderer.drawEmoji(emoji, 4, y, false);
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

    private void drawTooltip(List<String> lines, int mouseX, int mouseY) {
        if (lines.isEmpty()) {
            return;
        }
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, this.fontRenderer.getStringWidth(line));
        }
        int height = lines.size() * 9;
        int x = mouseX + 8;
        int y = Math.max(0, mouseY - height - 2);
        if (x + width + 4 > this.screen.width) {
            x = this.screen.width - width - 4;
        }
        Gui.drawRect(x - 2, y - 2, x + width + 2, y + height + 1, 0xF0100010);
        for (int i = 0; i < lines.size(); ++i) {
            this.fontRenderer.drawStringWithShadow(lines.get(i), x, y + i * 9, 0xFFFFFF);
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
        int x = this.screen.width - 14;
        int y = this.screen.height - 14;
        return mouseX >= x && mouseX < x + 12 && mouseY >= y && mouseY < y + 12;
    }

    private int getMouseX() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return Mouse.getX() * this.screen.width / minecraft.displayWidth;
    }

    private int getMouseY() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return this.screen.height - Mouse.getY() * this.screen.height / minecraft.displayHeight - 1;
    }
}
