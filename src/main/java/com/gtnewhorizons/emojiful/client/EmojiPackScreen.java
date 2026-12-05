package com.gtnewhorizons.emojiful.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.viewport.GuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.widget.scroll.VerticalScrollData;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.gtnewhorizons.emojiful.ClientEmojiHandler;
import com.gtnewhorizons.emojiful.Constants;
import com.gtnewhorizons.emojiful.util.EmojiPacks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Lists the packs of the configured pack index and downloads the one that gets clicked.
 * <p>
 * ModularUI builds the panel inside the screen constructor, before any field of this class is assigned. The panel is
 * therefore created by a static method that receives the pack list and the index error as arguments instead of reading
 * instance state.
 */
@SideOnly(Side.CLIENT)
public class EmojiPackScreen extends ModularScreen {

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 220;
    private static final int TOOLBAR_H = 16;
    private static final int ROW_H = 14;

    private static final int PANEL_FILL = 0xE0101010;
    private static final int PANEL_BORDER = 0xFF5A5A5A;
    private static final int ROW_HOVER = 0x40FFFFFF;
    private static final int TEXT = 0xFFE8E8E8;
    private static final int TEXT_MUTED = 0xFFAAAAAA;
    private static final int TEXT_ERROR = 0xFFFF6A6A;
    private static final int ACCENT = 0xFF5EA8FF;

    public EmojiPackScreen(List<EmojiPacks.Pack> packs, String error) {
        super(Constants.MOD_ID, context -> buildPanel(packs, error));
        useTheme("vanilla_dark");
    }

    private static ModularPanel buildPanel(List<EmojiPacks.Pack> packs, String error) {
        Browser browser = new Browser(packs, error);

        ModularPanel panel = ModularPanel.defaultPanel("emojiful_packs").size(PANEL_W, PANEL_H)
                .background(new Rectangle().color(PANEL_FILL));
        panel.child(bar(PANEL_W, 1).top(0));
        panel.child(bar(PANEL_W, 1).bottom(0));
        panel.child(bar(1, PANEL_H).left(0));
        panel.child(bar(1, PANEL_H).right(0));
        panel.child(bar(PANEL_W - 2, 1).left(1).top(TOOLBAR_H));

        panel.child(IKey.lang("emojiful.menu.packs.title").asWidget().left(6).top((TOOLBAR_H - 8) / 2).color(TEXT));
        panel.child(ButtonWidget.panelCloseButton().size(12).right(3).top(2));

        List<PackRow> rows = new ArrayList<>();
        for (EmojiPacks.Pack pack : browser.packs) {
            rows.add(new PackRow(browser, pack));
        }
        if (!rows.isEmpty()) {
            panel.child(
                    new Grid().width(PANEL_W - 10).height(PANEL_H - TOOLBAR_H - 24).left(5).top(TOOLBAR_H + 3)
                            .scrollable(new VerticalScrollData(true)).gridOf(1, rows));
        }
        panel.child(Flow.row().size(PANEL_W - 10, 2).left(5).bottom(15).overlay(new ProgressBar(browser)));
        panel.child(Flow.row().size(PANEL_W - 10, 10).left(5).bottom(4).overlay(new StatusLine(browser)));
        panel.child(bar(PANEL_W - 2, 1).left(1).bottom(TOOLBAR_H));
        return panel;
    }

    private static Flow bar(int width, int height) {
        return Flow.row().size(width, height).background(new Rectangle().color(PANEL_BORDER));
    }

    /**
     * Holds the packs and the download state that the rows and the status line of the panel share.
     */
    private static final class Browser {

        private final List<EmojiPacks.Pack> packs;

        private volatile String status;
        private volatile boolean failed;
        private volatile boolean busy;
        private volatile long progressDone;
        private volatile long progressTotal;

        private Browser(List<EmojiPacks.Pack> packs, String error) {
            this.packs = packs == null ? new ArrayList<>() : packs;
            if (error != null) {
                this.status = error;
                this.failed = true;
            } else if (this.packs.isEmpty()) {
                this.status = I18n.format("emojiful.menu.packs.no_index");
            }
        }

        private void download(EmojiPacks.Pack pack) {
            if (this.busy) {
                return;
            }
            this.busy = true;
            this.failed = false;
            this.progressDone = 0;
            this.progressTotal = 0;
            this.status = I18n.format("emojiful.menu.packs.downloading", pack.name);
            Thread thread = new Thread(() -> {
                try {
                    EmojiPacks.install(pack, (done, total) -> {
                        this.progressDone = done;
                        this.progressTotal = total;
                    });
                    Minecraft.getMinecraft().func_152344_a(() -> {
                        this.busy = false;
                        this.status = I18n.format("emojiful.menu.packs.done", pack.name);
                        ClientEmojiHandler.reload();
                    });
                } catch (Exception e) {
                    Constants.LOG.warn("Could not download the emoji pack " + pack.name, e);
                    Minecraft.getMinecraft().func_152344_a(() -> {
                        this.busy = false;
                        this.failed = true;
                        this.status = I18n.format("emojiful.menu.packs.failed", String.valueOf(e.getMessage()));
                    });
                }
            }, "Emojiful Pack Download");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static final class PackRow extends ButtonWidget<PackRow> {

        private PackRow(Browser browser, EmojiPacks.Pack pack) {
            boolean installed = EmojiPacks.installedFile(pack).isFile();
            size(PANEL_W - 10, ROW_H);
            background(new Rectangle().color(0x00000000));
            hoverBackground(new Rectangle().color(ROW_HOVER));
            child(IKey.str(pack.name).asWidget().left(4).top(3).color(installed ? ACCENT : TEXT));
            String label = pack.count > 0
                    ? pack.count + (installed ? " · " + I18n.format("emojiful.menu.packs.installed") : "")
                    : installed ? I18n.format("emojiful.menu.packs.installed") : "";
            child(IKey.str(label).asWidget().right(6).top(4).color(TEXT_MUTED));
            addTooltipLine(I18n.format("emojiful.menu.packs.add"));
            onMouseTapped(mouseButton -> {
                browser.download(pack);
                return true;
            });
        }
    }

    /**
     * Thin bar that fills up while the pack json is read.
     */
    private static final class ProgressBar implements IDrawable {

        private final Browser browser;

        private ProgressBar(Browser browser) {
            this.browser = browser;
        }

        @Override
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            long total = this.browser.progressTotal;
            if (!this.browser.busy || total <= 0) {
                return;
            }
            float ratio = Math.min(1F, this.browser.progressDone / (float) total);
            new Rectangle().color(0x30FFFFFF).draw(context, x, y, width, height, widgetTheme);
            new Rectangle().color(ACCENT).draw(context, x, y, Math.max(1, (int) (width * ratio)), height, widgetTheme);
        }
    }

    private static final class StatusLine implements IDrawable {

        private final Browser browser;

        private StatusLine(Browser browser) {
            this.browser = browser;
        }

        @Override
        public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme) {
            String text = this.browser.status;
            if (text == null || text.isEmpty()) {
                return;
            }
            long total = this.browser.progressTotal;
            if (this.browser.busy && total > 0) {
                int percent = (int) Math.min(100L, this.browser.progressDone * 100L / total);
                text = I18n.format("emojiful.menu.packs.progress", text, percent);
            }
            Minecraft minecraft = Minecraft.getMinecraft();
            String fitted = minecraft.fontRenderer.trimStringToWidth(text, width);
            if (fitted.length() < text.length() && fitted.length() > 3) {
                fitted = fitted.substring(0, fitted.length() - 3) + "...";
            }
            minecraft.fontRenderer
                    .drawStringWithShadow(fitted, x, y + 1, this.browser.failed ? TEXT_ERROR : TEXT_MUTED);
        }
    }
}
