package wailareborn.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.Loader;
import wailareborn.BarStyle;
import wailareborn.Config;
import wailareborn.client.Animation;
import wailareborn.client.Numbers;
import wailareborn.client.Theme;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.CellsElement;
import wailareborn.client.element.FluidElement;
import wailareborn.client.render.Draw;
import wailareborn.client.render.ModelRenderer;

/** All progress bars next to each other, and the settings of the one that was clicked. */
public class BarsScreen extends GuiScreen {

    private static final int PADDING = 8;
    private static final int TABS = 21;
    private static final int HEADER = 54;
    private static final int FOOTER = 24;
    /** Name, the highest bar and the space around them. */
    private static final int CELL = 38;
    private static final int GAP = 6;
    private static final int MIN_CELL_WIDTH = 130;

    /** Kept between openings. */
    private static String selected = "energy";

    private final GuiScreen parent;
    private final List<String> kinds = new ArrayList<>();
    private final List<SettingRow> rows = new ArrayList<>();
    private final ScrollBar settingsBar = new ScrollBar(), barsBar = new ScrollBar();
    private ScaledResolution resolution;
    private int panelWidth;
    /** Whether the settings are for all bars instead of the selected one. */
    private boolean all;
    /** Row whose slider is held. */
    private SettingRow held;

    public BarsScreen(GuiScreen parent) {
        this.parent = parent;
        boolean networks = Loader.isModLoaded("appliedenergistics2");
        for (String kind : BarStyle.kinds()) {
            if (kind.equals("vis") && !Loader.isModLoaded("Thaumcraft")) continue;
            if (kind.equals("mana") && !Loader.isModLoaded("Botania")) continue;
            if (kind.equals("lifeEssence") && !Loader.isModLoaded("AWWayofTime")) continue;
            boolean network = kind.equals("network") || kind.equals("channels")
                || kind.equals("cells")
                || kind.equals("crafting");
            if (networks || !network) kinds.add(kind);
        }
        select(kinds.contains(selected) ? selected : kinds.get(0));
    }

    private void select(String kind) {
        selected = kind;
        held = null;
        String bars = Config.BARS, prefix = kind + ".";
        rows.clear();
        add(new SettingRow.Styles(bars, prefix + "style", kind));
        if (!all) {
            rows.add(new SettingRow.Choice(bars, prefix + "colors"));
            rows.add(new SettingRow.Color(bars, prefix + "color1"));
            rows.add(new SettingRow.Color(bars, prefix + "color2"));
        }
        add(new SettingRow.Slider(bars, prefix + "size", 1, "%.0f", 1));
        add(new SettingRow.Slider(bars, prefix + "radius", 0.5, "%.1f", 1));
        add(new SettingRow.Slider(bars, prefix + "background", 0.05, "%.0f%%", 100));
        add(new SettingRow.Choice(bars, prefix + "label"));
        // The others only have percentages, times or small numbers.
        if (all || BarStyle.hasNumbers(kind)) add(new SettingRow.Choice(bars, prefix + "numbers"));
        if (all) return;
        rows.add(new SettingRow.Title("bars.all"));
        rows.add(new SettingRow.Link("bars.copyShape", () -> Config.copyBar(selected, false)));
        rows.add(new SettingRow.Link("bars.copyAll", () -> Config.copyBar(selected, true)));
    }

    /** Adds a setting that can also be changed for all bars at once. */
    private void add(SettingRow row) {
        rows.add(all ? row.forAllBars() : row);
    }

    private void setAll(boolean all) {
        this.all = all;
        settingsBar.by(-settingsBar.offset());
        select(selected);
    }

    @Override
    public void initGui() {
        resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        panelWidth = Math.min(190, width / 2);
        held = null;
        placeScrollBars();
    }

    @Override
    public void onGuiClosed() {
        Config.save();
    }

    // Layout

    private int listHeight() {
        return height - HEADER - FOOTER;
    }

    private void placeScrollBars() {
        int total = 4;
        for (SettingRow row : rows) total += row.height;
        settingsBar.place(panelWidth, HEADER, listHeight(), total);
        int lines = (kinds.size() + columns() - 1) / columns();
        barsBar.place(width, 0, height, lines * CELL + GAP * 2);
    }

    private int columns() {
        return width - panelWidth - GAP * 3 >= MIN_CELL_WIDTH * 2 ? 2 : 1;
    }

    private int cellWidth() {
        return (width - panelWidth - GAP * 2 - (columns() - 1) * GAP) / columns();
    }

    private int cellX(int index) {
        return panelWidth + GAP + index % columns() * (cellWidth() + GAP);
    }

    private int cellY(int index) {
        // In the middle of the screen if there is more space than needed.
        int lines = (kinds.size() + columns() - 1) / columns();
        int top = Math.max(GAP, (height - lines * CELL) / 2);
        return top + index / columns() * CELL - barsBar.offset();
    }

    private String kindAt(int mouseX, int mouseY) {
        for (int i = 0; i < kinds.size(); i++) {
            int x = cellX(i), y = cellY(i);
            if (mouseX >= x && mouseX < x + cellWidth() && mouseY >= y && mouseY < y + CELL - 4) return kinds.get(i);
        }
        return null;
    }

    private SettingRow rowAt(int mouseX, int mouseY) {
        if (mouseX < 0 || mouseX >= panelWidth || mouseY < HEADER || mouseY >= HEADER + listHeight()) return null;
        for (SettingRow row : rows) {
            int y = topOf(row);
            if (mouseY >= y && mouseY < y + row.height) return row;
        }
        return null;
    }

    private int topOf(SettingRow row) {
        int y = HEADER - settingsBar.offset();
        for (SettingRow other : rows) {
            if (other == row) break;
            y += other.height;
        }
        return y;
    }

    private int tabWidth() {
        return (panelWidth - PADDING * 2 - 2) / 2;
    }

    private int tabX(int index) {
        return PADDING + index * (tabWidth() + 2);
    }

    private int buttonWidth() {
        return (panelWidth - PADDING * 2 - 4) / 3;
    }

    private int buttonX(int index) {
        return PADDING + index * (buttonWidth() + 2);
    }

    // Drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) drawDefaultBackground();
        // The tooltip is not drawn while this is open, so nobody else does it.
        Animation.nextFrame();
        followMouse(mouseX);
        placeScrollBars();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        String hovered = settingsBar.isHeld() || barsBar.isHeld() || held != null || barsBar.over(mouseX, mouseY) ? null
            : kindAt(mouseX, mouseY);
        for (int i = 0; i < kinds.size(); i++) cell(
            i,
            kinds.get(i)
                .equals(hovered));
        barsBar.draw(mouseX, mouseY);
        panel(mouseX, mouseY);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Looks like a tooltip, so that the colours are seen as they will be. */
    private void cell(int index, boolean hovered) {
        String kind = kinds.get(index);
        int x = cellX(index), y = cellY(index), w = cellWidth(), h = CELL - 4;
        if (y + h < 0 || y > height) return;
        Theme theme = Theme.current();
        boolean active = all || kind.equals(selected);
        Draw.rounded(x, y, w, h, 4, theme.top, theme.bottom);
        int border = active ? 0xFF7D9BFF : hovered ? 0x90FFFFFF : 0x28FFFFFF;
        Draw.border(x, y, w, h, 4, active ? 1 : 0.5f, border, border);
        Draw.text(I18n.format("wailareborn.bar." + kind), x + 6, y + 4, active ? theme.title : theme.text, 1);
        BarElement bar = example(kind, index);
        int space = h - 13;
        bar.draw(x + 6, y + 12 + (space - bar.getHeight()) / 2, w - 12, 1);
    }

    /** Goes up and down, to show how the bar looks when it is empty, full and moving. */
    private static BarElement example(String kind, int index) {
        float time = Minecraft.getSystemTime() % 1000000L / 1000f;
        float part = Config.animations ? 0.52f + 0.46f * MathHelper.sin(time * 0.7f + index * 0.9f) : 0.65f;
        String percent = (int) (part * 100) + "%";
        String key = "sample." + kind;
        switch (kind) {
            case "energy":
                return new BarElement(key, part, 0xE8B923, numbers(kind, part, 65536) + " EU").withoutTrail();
            case "recipe":
                String left = String.format("%.1f", part * 10);
                String label = I18n.format("wailareborn.recipe") + ": " + left + " / ";
                return new BarElement(key, part, 0x3FA9F5, label + I18n.format("wailareborn.seconds", "10.0"))
                    .withoutTrail();
            case "fluids":
                return FluidElement
                    .tank("sample.water", new FluidStack(FluidRegistry.WATER, 1 + (int) (part * 64000)), 64000);
            case "health":
                int color = part > 0.5f ? Draw.mix(0xF2C230, 0x4CC94A, part * 2 - 1)
                    : Draw.mix(0xE5383B, 0xF2C230, part * 2);
                return new BarElement(key, part, color, Math.round(part * 20) + " / 20");
            case "network":
                return new BarElement(key, part, 0x9B6BFF, numbers(kind, part, 80000) + " AE").withoutTrail();
            case "vis":
                return new BarElement(key, part, 0xAE82FF, "Ordo " + numbers(kind, part, 64)).withoutTrail();
            case "mana":
                return new BarElement(key, part, 0x37BFFF, numbers(kind, part, 1000000)).withoutTrail();
            case "lifeEssence":
                return new BarElement(key, part, 0xDC3254, numbers(kind, part, 10000) + " LP").withoutTrail();
            case "channels":
                return new BarElement(key, part, CellsElement.color(part), Math.round(part * 32) + " / 32")
                    .withoutTrail();
            case "cells":
                String bytes = I18n.format(
                    "wailareborn.bytes",
                    Numbers.of(kind, Math.round(part * 65536)),
                    Numbers.whole(kind, 65536));
                return new BarElement(key, part, CellsElement.color(part), bytes).withoutTrail();
            case "mods":
                return new BarElement(key, part, 0xD13A30, numbers(kind, part, 40000) + " RF").withoutTrail();
            default:
                return new BarElement(key, part, BarStyle.standardColor(kind), percent).withoutTrail();
        }
    }

    private static String numbers(String kind, float part, int max) {
        return Numbers.of(kind, Math.round(part * max), max);
    }

    private void panel(int mouseX, int mouseY) {
        int x = PADDING, w = panelWidth - PADDING * 2;
        drawRect(0, 0, panelWidth, height, 0xE0151821);
        drawRect(panelWidth - 1, 0, panelWidth, height, 0xFF2C3040);
        fontRendererObj.drawStringWithShadow(I18n.format("wailareborn.config.bars"), x, 8, 0xFFFFFFFF);
        for (int i = 0; i < 2; i++) {
            String text = I18n.format(i == 0 ? "wailareborn.gui.bars.one" : "wailareborn.gui.bars.every");
            boolean active = all == (i == 1);
            Widgets.button(fontRendererObj, text, tabX(i), TABS, tabWidth(), mouseX, mouseY, active, true);
        }
        String name = I18n.format(all ? "wailareborn.gui.bars.colors" : "wailareborn.bar." + selected);
        fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(name, w), x, 42, 0xFF7D9BFF);

        SettingRow hovered = settingsBar.isHeld() || settingsBar.over(mouseX, mouseY) ? null : rowAt(mouseX, mouseY);
        ModelRenderer.clip(resolution, 0, HEADER, panelWidth, listHeight());
        int y = HEADER - settingsBar.offset();
        for (SettingRow row : rows) {
            if (y + row.height > HEADER && y < HEADER + listHeight()) {
                row.draw(fontRendererObj, x, y, w, row == hovered || row == held);
            }
            y += row.height;
        }
        ModelRenderer.endClip();
        settingsBar.draw(mouseX, mouseY);

        int footer = height - 19;
        button(I18n.format("wailareborn.gui.reset"), 0, footer, mouseX, mouseY, false);
        button(I18n.format("wailareborn.gui.resetAll"), 1, footer, mouseX, mouseY, false);
        button(I18n.format("gui.done"), 2, footer, mouseX, mouseY, true);

        if (hovered != null && held == null && hovered.description() != null) {
            drawHoveringText(
                fontRendererObj.listFormattedStringToWidth(hovered.description(), 160),
                mouseX,
                mouseY,
                fontRendererObj);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
        }
    }

    private void button(String text, int index, int y, int mouseX, int mouseY, boolean active) {
        Widgets.button(fontRendererObj, text, buttonX(index), y, buttonWidth(), mouseX, mouseY, active, true);
    }

    // Input

    private float exactY(int pixels) {
        return height - pixels * (float) height / mc.displayHeight;
    }

    /** Called every frame, because the game delivers mouse events only once per tick. */
    private void followMouse(int mouseX) {
        if (!Mouse.isButtonDown(0)) return;
        if (settingsBar.isHeld()) {
            settingsBar.drag(exactY(Mouse.getY()));
        } else if (barsBar.isHeld()) {
            barsBar.drag(exactY(Mouse.getY()));
        } else if (held != null) {
            held.drag(mouseX - PADDING, panelWidth - PADDING * 2);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        if (mouseX >= panelWidth) {
            if (barsBar.over(mouseX, mouseY)) {
                barsBar.grab(exactY(Mouse.getEventY()));
                return;
            }
            String kind = kindAt(mouseX, mouseY);
            if (kind == null) return;
            all = false;
            select(kind);
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (Widgets.over(tabX(i), TABS, tabWidth(), mouseX, mouseY)) {
                setAll(i == 1);
                return;
            }
        }
        int footer = height - 19;
        if (Widgets.over(buttonX(0), footer, buttonWidth(), mouseX, mouseY)) {
            if (all) Config.resetBarShapes();
            else Config.reset(Config.BARS, BarStyle.settings(selected, true, true));
        } else if (Widgets.over(buttonX(1), footer, buttonWidth(), mouseX, mouseY)) {
            Config.resetBars();
        } else if (Widgets.over(buttonX(2), footer, buttonWidth(), mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        } else if (settingsBar.over(mouseX, mouseY)) {
            settingsBar.grab(exactY(Mouse.getEventY()));
        } else {
            SettingRow row = rowAt(mouseX, mouseY);
            if (row == null) return;
            held = row;
            row.mouseY = mouseY - topOf(row);
            row.click(mouseX - PADDING, panelWidth - PADDING * 2);
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        settingsBar.release();
        barsBar.release();
        held = null;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        (mouseX < panelWidth ? settingsBar : barsBar).by(wheel > 0 ? -16 : 16);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }
}
