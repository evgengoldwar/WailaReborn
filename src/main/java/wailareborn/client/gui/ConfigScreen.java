package wailareborn.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import wailareborn.Config;
import wailareborn.client.Preview;
import wailareborn.client.render.Draw;
import wailareborn.client.render.ModelRenderer;

/** Settings with a live tooltip that can be dragged around the screen. Every change is visible at once. */
public class ConfigScreen extends GuiScreen {

    private static final int HEADER = 42;
    private static final int FOOTER = 24;
    private static final int PADDING = 8;
    /** Distance at which a dragged tooltip snaps to the middle of the screen. */
    private static final int SNAP = 5;

    /** Kept between openings. */
    private static boolean panelOnRight;

    private final GuiScreen parent;
    private final Preview preview = new Preview();
    private final List<SettingRow> rows = new ArrayList<>();
    private ScaledResolution resolution;

    private int panelX, panelWidth;
    private int scroll;
    /** Row whose slider is held. */
    private SettingRow held;
    private boolean dragging;
    /** The scroll bar is held, and where, relative to its top. */
    private boolean scrolling;
    private float grabBar;
    /** Where the tooltip was grabbed, relative to its corner. */
    private float grabX, grabY;
    private boolean snappedX, snappedY;

    public ConfigScreen(GuiScreen parent) {
        this.parent = parent;
        String client = Config.CLIENT, server = Config.SERVER;
        rows.add(new SettingRow.Toggle(client, "enabled"));
        rows.add(new SettingRow.Title("look"));
        rows.add(new SettingRow.Choice(client, "theme"));
        rows.add(new SettingRow.Slider(client, "scale", 0.05, "%.0f%%", 100));
        rows.add(new SettingRow.Toggle(client, "showModel"));
        rows.add(new SettingRow.Slider(client, "modelSize", 1, "%.0f", 1));
        rows.add(new SettingRow.Choice(client, "blockRotation"));
        rows.add(new SettingRow.Toggle(client, "animations"));
        rows.add(new SettingRow.Title("content"));
        rows.add(new SettingRow.Toggle(client, "showEntities"));
        rows.add(new SettingRow.Toggle(client, "showFluids"));
        rows.add(new SettingRow.Toggle(client, "showHarvest"));
        rows.add(new SettingRow.Toggle(client, "showBreakProgress"));
        rows.add(new SettingRow.Toggle(client, "showMachineInfo"));
        rows.add(new SettingRow.Toggle(client, "showModName"));
        rows.add(new SettingRow.Title("position"));
        rows.add(new SettingRow.Slider(client, "anchorX", 0.01, "%.0f%%", 100));
        rows.add(new SettingRow.Slider(client, "anchorY", 0.01, "%.0f%%", 100));
        rows.add(new SettingRow.Title("other"));
        rows.add(new SettingRow.Slider(client, "extraReach", 1, "%.0f", 1));
        rows.add(new SettingRow.Toggle(client, "hideWaila"));
        rows.add(new SettingRow.Title("server"));
        rows.add(new SettingRow.Toggle(server, "sendInventories"));
        rows.add(new SettingRow.Toggle(server, "sendEffects"));
    }

    @Override
    public void initGui() {
        resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        panelWidth = Math.min(176, width / 2);
        panelX = panelOnRight ? width - panelWidth : 0;
        scrollBy(0);
        // For holding the arrow keys.
        Keyboard.enableRepeatEvents(true);
        preview.update();
    }

    @Override
    public void updateScreen() {
        preview.update();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        Config.save();
    }

    // Drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // In a world the game stays visible, to see the tooltip as it will be.
        if (mc.theWorld == null) drawDefaultBackground();

        followMouse(mouseX);
        preview.draw(resolution, partialTicks);

        // Icons in the tooltip leave depth values that would cut holes into the panel.
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        frame(mouseX, mouseY);
        if (dragging) {
            if (snappedX) Draw.line(width / 2f, 0, width / 2f, height, 0.5f, 0xC07D9BFF);
            if (snappedY) Draw.line(0, height / 2f, width, height / 2f, 0.5f, 0xC07D9BFF);
        } else {
            panel(mouseX, mouseY);
        }
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Outline that shows where the tooltip is, also when it is hidden. */
    private void frame(int mouseX, int mouseY) {
        boolean shown = preview.isShown();
        boolean hovered = dragging || !inPanel(mouseX) && preview.contains(mouseX, mouseY);
        if (shown && !hovered) return;
        float x = preview.getLeft(), y = preview.getTop(), w = preview.getWidth(), h = preview.getHeight();
        int color = hovered ? 0xFF7D9BFF : 0x80FFFFFF;
        if (!shown) Draw.rounded(x, y, w, h, 4, 0x50000000);
        Draw.border(x - 2, y - 2, w + 4, h + 4, 5, 0.75f, color, color);
        if (!shown) {
            String text = I18n.format("wailareborn.gui.hidden");
            drawCenteredString(fontRendererObj, text, (int) (x + w / 2), (int) (y + h / 2) - 4, 0xFFC8CCD8);
        }
    }

    private void panel(int mouseX, int mouseY) {
        int x = panelX + PADDING, w = panelWidth - PADDING * 2;
        drawRect(panelX, 0, panelX + panelWidth, height, 0xE0151821);
        int edge = panelOnRight ? panelX : panelX + panelWidth - 1;
        drawRect(edge, 0, edge + 1, height, 0xFF2C3040);

        fontRendererObj.drawStringWithShadow("WailaReborn", x, 8, 0xFFFFFFFF);
        button(panelOnRight ? "<<" : ">>", x + w - 20, 4, 20, mouseX, mouseY, false, true);
        for (Preview.Example example : Preview.Example.values()) {
            button(
                I18n.format(
                    "wailareborn.gui.example." + example.name()
                        .toLowerCase(Locale.ROOT)),
                tabX(example.ordinal()),
                22,
                tabWidth(),
                mouseX,
                mouseY,
                preview.getExample() == example,
                preview.isAvailable(example));
        }

        SettingRow hovered = scrolling || overScrollBar(mouseX, mouseY) ? null : rowAt(mouseX, mouseY);
        ModelRenderer.clip(resolution, panelX, HEADER, panelWidth, listHeight());
        int y = HEADER - scroll;
        for (SettingRow row : rows) {
            if (y + row.height > HEADER && y < HEADER + listHeight()) {
                row.draw(fontRendererObj, x, y, w, row == hovered || row == held);
            }
            y += row.height;
        }
        ModelRenderer.endClip();
        if (maxScroll() > 0) {
            boolean active = scrolling || overScrollBar(mouseX, mouseY);
            int left = panelX + panelWidth - 6;
            Draw.rounded(left, HEADER, 4, listHeight(), 2, 0x30FFFFFF);
            Draw.rounded(left, barTop(), 4, barHeight(), 2, active ? 0xFFFFFFFF : 0x90FFFFFF);
        }

        int half = (w - 4) / 2;
        button(I18n.format("wailareborn.gui.reset"), x, height - 19, half, mouseX, mouseY, false, true);
        button(I18n.format("gui.done"), x + w - half, height - 19, half, mouseX, mouseY, true, true);

        String hint = I18n.format("wailareborn.gui.hint");
        int hintX = panelOnRight ? 0 : panelWidth;
        // Above the hotbar when the game is visible.
        int bottom = mc.theWorld == null ? height - 4 : height - 52;
        List<String> lines = fontRendererObj.listFormattedStringToWidth(hint, width - panelWidth - 12);
        for (int i = 0; i < lines.size(); i++) {
            drawCenteredString(
                fontRendererObj,
                lines.get(i),
                hintX + (width - panelWidth) / 2,
                bottom - (lines.size() - i) * 10,
                0xC0FFFFFF);
        }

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

    private void button(String text, int x, int y, int w, int mouseX, int mouseY, boolean active, boolean enabled) {
        boolean hovered = enabled && over(x, y, w, mouseX, mouseY);
        int color = active ? 0xFF4A62C0 : 0xFF2C3040;
        if (hovered) color = Draw.mix(color, 0xFFFFFFFF, 0.15f);
        Draw.rounded(x, y, w, 15, 3, color);
        text = fontRendererObj.trimStringToWidth(text, w - 4);
        drawCenteredString(fontRendererObj, text, x + w / 2, y + 4, enabled ? 0xFFFFFFFF : 0xFF5C6275);
    }

    // Layout

    private static boolean over(int x, int y, int w, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 15;
    }

    private boolean inPanel(int mouseX) {
        return mouseX >= panelX && mouseX < panelX + panelWidth;
    }

    private int tabWidth() {
        return (panelWidth - PADDING * 2 - 4) / 3;
    }

    private int tabX(int index) {
        return panelX + PADDING + index * (tabWidth() + 2);
    }

    private int listHeight() {
        return height - HEADER - FOOTER;
    }

    private int maxScroll() {
        int total = 4;
        for (SettingRow row : rows) total += row.height;
        return Math.max(0, total - listHeight());
    }

    private void scrollBy(int amount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll + amount));
    }

    private float barHeight() {
        return Math.max(16, (float) listHeight() * listHeight() / (listHeight() + maxScroll()));
    }

    private float barTop() {
        return HEADER + (listHeight() - barHeight()) * scroll / Math.max(1, maxScroll());
    }

    /** Covers the whole strip next to the rows, since the bar itself is too thin to hit. */
    private boolean overScrollBar(int mouseX, int mouseY) {
        return maxScroll() > 0 && mouseX >= panelX + panelWidth - PADDING
            && mouseX < panelX + panelWidth
            && mouseY >= HEADER
            && mouseY < HEADER + listHeight();
    }

    private void dragScrollBar(float mouseY) {
        float free = listHeight() - barHeight();
        if (free <= 0) return;
        scroll = Math.round((mouseY - grabBar - HEADER) / free * maxScroll());
        scrollBy(0);
    }

    private SettingRow rowAt(int mouseX, int mouseY) {
        if (!inPanel(mouseX) || mouseY < HEADER || mouseY >= HEADER + listHeight()) return null;
        int y = HEADER - scroll;
        for (SettingRow row : rows) {
            if (mouseY >= y && mouseY < y + row.height) return row;
            y += row.height;
        }
        return null;
    }

    // Input

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        if (inPanel(mouseX)) {
            clickPanel(mouseX, mouseY);
        } else if (preview.contains(mouseX, mouseY)) {
            dragging = true;
            grabX = exactX(Mouse.getEventX()) - preview.getLeft();
            grabY = exactY(Mouse.getEventY()) - preview.getTop();
        }
    }

    private void clickPanel(int mouseX, int mouseY) {
        int x = panelX + PADDING, w = panelWidth - PADDING * 2, half = (w - 4) / 2;
        if (over(x + w - 20, 4, 20, mouseX, mouseY)) {
            panelOnRight = !panelOnRight;
            panelX = panelOnRight ? width - panelWidth : 0;
            return;
        }
        for (Preview.Example example : Preview.Example.values()) {
            if (over(tabX(example.ordinal()), 22, tabWidth(), mouseX, mouseY)) {
                preview.setExample(example);
                return;
            }
        }
        if (over(x, height - 19, half, mouseX, mouseY)) {
            Config.resetClient();
            preview.update();
            return;
        }
        if (over(x + w - half, height - 19, half, mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (overScrollBar(mouseX, mouseY)) {
            scrolling = true;
            boolean onBar = mouseY >= barTop() && mouseY < barTop() + barHeight();
            // A click beside the bar brings its middle to the mouse.
            float exactY = exactY(Mouse.getEventY());
            grabBar = onBar ? exactY - barTop() : barHeight() / 2;
            dragScrollBar(exactY);
            return;
        }
        SettingRow row = rowAt(mouseX, mouseY);
        if (row == null) return;
        held = row;
        if (row.click(mouseX - x, w)) {
            showExampleFor(row);
            preview.update();
        }
    }

    /** Switches to an example on which the changed setting can be seen. */
    private void showExampleFor(SettingRow row) {
        switch (row.name) {
            case "showEntities":
                preview.setExample(Preview.Example.MOB);
                break;
            case "showFluids":
                preview.setExample(Preview.Example.FLUID);
                break;
            case "showHarvest":
            case "showBreakProgress":
            case "blockRotation":
                preview.setExample(Preview.Example.BLOCK);
                break;
            default:
        }
    }

    /**
     * Moves whatever is held. The game delivers mouse events only once per tick, 20 times per second, so this reads the
     * mouse directly and is called every frame.
     */
    private void followMouse(int mouseX) {
        // The release arrives with the next tick, until then nothing should move any more.
        if (!Mouse.isButtonDown(0)) return;
        if (dragging) {
            moveTo(exactX(Mouse.getX()) - grabX, exactY(Mouse.getY()) - grabY, !isShiftKeyDown());
        } else if (scrolling) {
            dragScrollBar(exactY(Mouse.getY()));
        } else if (held != null) {
            held.drag(mouseX - panelX - PADDING, panelWidth - PADDING * 2);
        }
    }

    /** Converts from pixels of the window without rounding, for smooth movement at a large GUI scale. */
    private float exactX(int pixels) {
        return pixels * (float) width / mc.displayWidth;
    }

    private float exactY(int pixels) {
        return height - pixels * (float) height / mc.displayHeight;
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        dragging = false;
        scrolling = false;
        snappedX = snappedY = false;
        held = null;
    }

    private void moveTo(float left, float top, boolean snap) {
        snappedX = snap && Math.abs(left + preview.getWidth() / 2 - width / 2f) < SNAP;
        snappedY = snap && Math.abs(top + preview.getHeight() / 2 - height / 2f) < SNAP;
        setAnchor("anchorX", snappedX ? 0.5f : preview.anchorX(left));
        setAnchor("anchorY", snappedY ? 0.5f : preview.anchorY(top));
    }

    private static void setAnchor(String name, float value) {
        Config.set(Config.CLIENT, name, String.format(Locale.ROOT, "%.4f", value));
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (!dragging && inPanel(mouseX)) {
            scrollBy(wheel > 0 ? -16 : 16);
        } else if (dragging || preview.contains(mouseX, mouseY)) {
            float scale = Math.max(0.5f, Math.min(3f, Config.scale + (wheel > 0 ? 0.05f : -0.05f)));
            Config.set(Config.CLIENT, "scale", String.format(Locale.ROOT, "%.2f", scale));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        switch (keyCode) {
            case Keyboard.KEY_ESCAPE:
                mc.displayGuiScreen(parent);
                break;
            case Keyboard.KEY_LEFT:
                moveTo(preview.getLeft() - 1, preview.getTop(), false);
                break;
            case Keyboard.KEY_RIGHT:
                moveTo(preview.getLeft() + 1, preview.getTop(), false);
                break;
            case Keyboard.KEY_UP:
                moveTo(preview.getLeft(), preview.getTop() - 1, false);
                break;
            case Keyboard.KEY_DOWN:
                moveTo(preview.getLeft(), preview.getTop() + 1, false);
                break;
            default:
        }
    }
}
