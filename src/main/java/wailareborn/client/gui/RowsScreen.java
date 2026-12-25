package wailareborn.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import wailareborn.client.Preview;
import wailareborn.client.RowScanner;
import wailareborn.client.Rows;
import wailareborn.client.Rows.Mode;
import wailareborn.client.Rows.Row;
import wailareborn.client.render.Draw;
import wailareborn.client.render.ModelRenderer;

/** List of every row that a tooltip can have, grouped by mod. Each can be shown, hidden or moved behind shift. */
public class RowsScreen extends GuiScreen {

    private enum Tab {
        /** Rows of what the player looked at last. */
        SEEN,
        ALL,
        CHANGED
    }

    /** One line of the list: the title of a mod if there is no row. */
    private static final class Line {

        final String mod;
        final List<Row> group;
        final Row row;

        Line(String mod, List<Row> group, Row row) {
            this.mod = mod;
            this.group = group;
            this.row = row;
        }
    }

    private static final int PADDING = 8;
    private static final int LIST_TOP = 60;
    private static final int FOOTER = 24;
    private static final int LINE = 16;
    /** Width of one of the three parts of the switch. */
    private static final int PART = 15;
    private static final int SWITCH = PART * 3;
    /** Examples that fit into one tooltip. */
    private static final int PAGE = 10;
    private static final int[] COLORS = { 0xFF3F9A4C, 0xFFB98A24, 0xFFB04242 };

    /** Kept between openings. */
    private static final Set<String> OPEN = new HashSet<>(Collections.singleton(Rows.OURS));

    private final GuiScreen parent;
    private final Preview preview = new Preview();
    private final ScrollBar scrollBar = new ScrollBar();
    private final List<Line> lines = new ArrayList<>();
    private ScaledResolution resolution;
    private GuiTextField search;
    private Tab tab = Preview.hasLastSeen() ? Tab.SEEN : Tab.ALL;
    private int panelWidth;
    private RowScanner scanner;
    private String message;
    /** Mode that is given to every row the mouse is dragged over. */
    private Mode painting;
    /** Identifies what the preview shows now. */
    private String shown = "";

    public RowsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        panelWidth = Math.min(280, width * 11 / 20);
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(fontRendererObj, PADDING + 4, 25, panelWidth - PADDING * 2 - 8, 10);
        search.setEnableBackgroundDrawing(false);
        search.setMaxStringLength(50);
        search.setText(text);
        search.setFocused(true);
        Keyboard.enableRepeatEvents(true);
        preview.fixAt((panelWidth + width) / 2f, height * 0.45f);
        painting = null;
        refresh();
        preview();
    }

    @Override
    public void updateScreen() {
        search.updateCursorCounter();
        if (scanner != null) {
            boolean finished = scanner.run();
            if (finished) {
                message = I18n.format("wailareborn.rows.found", scanner.found());
                if (!RowScanner.isComplete()) message += " " + I18n.format("wailareborn.rows.noWorld");
                scanner = null;
                tab = Tab.ALL;
            }
            refresh();
        }
        preview.update();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        Rows.highlight(null);
        Rows.save();
    }

    // List

    private void refresh() {
        String query = search.getText()
            .trim()
            .toLowerCase(Locale.ROOT);
        Map<String, List<Row>> groups = new LinkedHashMap<>();
        if (tab == Tab.SEEN) {
            for (String id : Preview.lastSeenRows()) {
                Row row = Rows.get(id);
                if (row != null) group(groups, row, query);
            }
        } else {
            for (Row row : Rows.all()) if (tab == Tab.ALL || row.isChanged()) group(groups, row, query);
        }
        List<String> mods = new ArrayList<>(groups.keySet());
        // Ours first, the others by name.
        mods.sort((a, b) -> {
            if (a.equals(Rows.OURS) != b.equals(Rows.OURS)) return a.equals(Rows.OURS) ? -1 : 1;
            return Rows.modName(a)
                .compareToIgnoreCase(Rows.modName(b));
        });
        lines.clear();
        for (String mod : mods) {
            List<Row> group = groups.get(mod);
            lines.add(new Line(mod, group, null));
            if (isOpen(mod)) for (Row row : group) lines.add(new Line(mod, group, row));
        }
        scrollBar.place(panelWidth, LIST_TOP, listHeight(), lines.size() * LINE + 4);
    }

    private static void group(Map<String, List<Row>> groups, Row row, String query) {
        if (!query.isEmpty() && !row.label()
            .toLowerCase(Locale.ROOT)
            .contains(query)
            && !Rows.modName(row.mod)
                .toLowerCase(Locale.ROOT)
                .contains(query))
            return;
        groups.computeIfAbsent(row.mod, mod -> new ArrayList<>())
            .add(row);
    }

    /** Short lists are always open. */
    private boolean isOpen(String mod) {
        return tab != Tab.ALL || !search.getText()
            .trim()
            .isEmpty() || OPEN.contains(mod);
    }

    private int listHeight() {
        return height - LIST_TOP - FOOTER;
    }

    private Line lineAt(int mouseX, int mouseY) {
        if (mouseX < 0 || mouseX >= panelWidth || mouseY < LIST_TOP || mouseY >= LIST_TOP + listHeight()) return null;
        if (scrollBar.isHeld() || scrollBar.over(mouseX, mouseY)) return null;
        int index = (mouseY - LIST_TOP + scrollBar.offset()) / LINE;
        return index < lines.size() ? lines.get(index) : null;
    }

    /** @return part of the switch under the mouse, or null */
    private Mode partAt(int mouseX) {
        int left = switchLeft();
        return mouseX < left || mouseX >= left + SWITCH ? null : Mode.values()[(mouseX - left) / PART];
    }

    private int switchLeft() {
        return panelWidth - PADDING - 2 - SWITCH;
    }

    /** @return null if the rows are not all in the same mode */
    private static Mode modeOf(Line line) {
        if (line.row != null) return line.row.mode;
        Mode mode = line.group.get(0).mode;
        for (Row row : line.group) if (row.mode != mode) return null;
        return mode;
    }

    private static void setMode(Line line, Mode mode) {
        if (line.row != null) {
            Rows.setMode(line.row, mode);
        } else {
            for (Row row : line.group) Rows.setMode(row, mode);
        }
    }

    // Preview

    /** Starts with something to see before the mouse is over a row. */
    private void preview() {
        shown = "";
        if (tab == Tab.SEEN) {
            preview.showLastSeen();
        } else if (!lines.isEmpty()) {
            preview(lines.get(0));
        } else {
            preview.showRows(Rows.OURS, new ArrayList<>());
        }
    }

    private void preview(Line line) {
        if (tab == Tab.SEEN) return;
        int page = line.row == null ? 0 : line.group.indexOf(line.row) / PAGE;
        String next = line.mod + "/" + page + "/" + line.group.size();
        if (next.equals(shown)) return;
        shown = next;
        List<Row> rows = line.group.subList(page * PAGE, Math.min(line.group.size(), (page + 1) * PAGE));
        preview.showRows(line.mod, new ArrayList<>(rows));
    }

    // Drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) drawDefaultBackground();
        if (scrollBar.isHeld() && Mouse.isButtonDown(0)) {
            scrollBar.drag(height - Mouse.getY() * (float) height / mc.displayHeight);
        }
        Line hovered = lineAt(mouseX, mouseY);
        if (hovered != null) {
            if (painting != null && Mouse.isButtonDown(0) && hovered.row != null) setMode(hovered, painting);
            preview(hovered);
        }
        Rows.highlight(hovered == null ? null : hovered.row);
        preview.draw(resolution, partialTicks);

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        panel(mouseX, mouseY, hovered);
        hint();
        if (hovered != null) description(hovered, mouseX, mouseY);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void panel(int mouseX, int mouseY, Line hovered) {
        int x = PADDING, w = panelWidth - PADDING * 2;
        drawRect(0, 0, panelWidth, height, 0xE0151821);
        drawRect(panelWidth - 1, 0, panelWidth, height, 0xFF2C3040);
        fontRendererObj.drawStringWithShadow(I18n.format("wailareborn.config.rows"), x, 8, 0xFFFFFFFF);

        Draw.rounded(x, 21, w, 15, 3, 0xFF0C0E14);
        if (search.getText()
            .isEmpty()) {
            fontRendererObj.drawStringWithShadow(I18n.format("wailareborn.rows.search"), x + 10, 25, 0xFF5C6275);
        }
        search.drawTextBox();
        // The text field turns off the blending that everything else needs.
        GL11.glEnable(GL11.GL_BLEND);
        for (Tab other : Tab.values()) {
            String key = "wailareborn.rows.tab." + other.name()
                .toLowerCase(Locale.ROOT);
            boolean enabled = other != Tab.SEEN || Preview.hasLastSeen();
            button(I18n.format(key), tabX(other), 40, tabWidth(), mouseX, mouseY, tab == other, enabled);
        }

        ModelRenderer.clip(resolution, 0, LIST_TOP, panelWidth, listHeight());
        int y = LIST_TOP - scrollBar.offset();
        for (Line line : lines) {
            if (y + LINE > LIST_TOP && y < LIST_TOP + listHeight()) draw(line, x, y, line == hovered, mouseX);
            y += LINE;
        }
        ModelRenderer.endClip();
        if (lines.isEmpty()) {
            String text = I18n.format("wailareborn.rows.nothing");
            drawCenteredString(fontRendererObj, text, panelWidth / 2, LIST_TOP + 20, 0xFF9AA2B8);
        }
        scrollBar.draw(mouseX, mouseY);

        int footer = height - 19;
        button(I18n.format("wailareborn.gui.reset"), footerX(0), footer, footerWidth(), mouseX, mouseY, false, true);
        String scan = scanner == null ? I18n.format("wailareborn.rows.scan") : (int) (scanner.progress() * 100) + "%";
        button(scan, footerX(1), footer, footerWidth(), mouseX, mouseY, scanner == null, scanner == null);
        if (scanner != null) {
            Draw.rounded(footerX(1), footer + 13, footerWidth() * scanner.progress(), 2, 1, 0xFF7D9BFF);
        }
        button(I18n.format("gui.done"), footerX(2), footer, footerWidth(), mouseX, mouseY, true, true);
    }

    private void draw(Line line, int x, int y, boolean hovered, int mouseX) {
        boolean title = line.row == null;
        if (title || hovered) {
            Draw.rounded(x - 3, y + 1, panelWidth - PADDING * 2 + 1, LINE - 2, 3, hovered ? 0x407D9BFF : 0x28FFFFFF);
        }
        Mode mode = modeOf(line);
        int space = switchLeft() - x - 6;
        String text;
        int left = x + 10, color;
        if (title) {
            fontRendererObj.drawStringWithShadow(isOpen(line.mod) ? "-" : "+", x + 1, y + 4, 0xFF9AA2B8);
            text = Rows.modName(line.mod) + " \u00a77" + line.group.size();
            color = 0xFF7D9BFF;
        } else {
            text = line.row.label();
            color = mode == Mode.HIDE ? 0xFF6C7285 : hovered ? 0xFFFFFFFF : 0xFFE6E9F2;
        }
        space -= 10;
        if (fontRendererObj.getStringWidth(text) > space) {
            text = fontRendererObj.trimStringToWidth(text, space - 6) + "...";
        }
        fontRendererObj.drawStringWithShadow(text, left, y + 4, color);

        Mode under = hovered ? partAt(mouseX) : null;
        Draw.rounded(switchLeft(), y + 2, SWITCH, LINE - 4, 3, 0xFF242835);
        for (Mode part : Mode.values()) {
            int partX = switchLeft() + part.ordinal() * PART;
            if (part == mode) {
                Draw.rounded(partX, y + 2, PART, LINE - 4, 3, COLORS[part.ordinal()]);
            } else if (part == under) {
                Draw.rounded(partX, y + 2, PART, LINE - 4, 3, 0x40FFFFFF);
            }
            icon(part, partX + PART / 2f, y + LINE / 2f, part == mode ? 0xFFFFFFFF : 0xFF7C8398);
        }
    }

    /** Check mark, arrow of the shift key and cross. */
    private static void icon(Mode mode, float x, float y, int color) {
        switch (mode) {
            case SHOW:
                Draw.line(x - 3, y, x - 1, y + 2.5f, 1.2f, color);
                Draw.line(x - 1, y + 2.5f, x + 3.5f, y - 3, 1.2f, color);
                break;
            case SHIFT:
                Draw.line(x - 3.5f, y + 0.5f, x, y - 3.5f, 1.2f, color);
                Draw.line(x, y - 3.5f, x + 3.5f, y + 0.5f, 1.2f, color);
                Draw.line(x, y - 3, x, y + 3.5f, 1.2f, color);
                break;
            default:
                Draw.line(x - 2.5f, y - 2.5f, x + 2.5f, y + 2.5f, 1.2f, color);
                Draw.line(x + 2.5f, y - 2.5f, x - 2.5f, y + 2.5f, 1.2f, color);
        }
    }

    private void hint() {
        String text = message == null ? I18n.format("wailareborn.rows.hint") : message;
        List<?> parts = fontRendererObj.listFormattedStringToWidth(text, width - panelWidth - 12);
        int bottom = mc.theWorld == null ? height - 4 : height - 52;
        for (int i = 0; i < parts.size(); i++) {
            drawCenteredString(
                fontRendererObj,
                (String) parts.get(i),
                (panelWidth + width) / 2,
                bottom - (parts.size() - i) * 10,
                0xC0FFFFFF);
        }
    }

    private void description(Line line, int mouseX, int mouseY) {
        Mode part = partAt(mouseX);
        List<String> text = new ArrayList<>();
        if (part != null) {
            text.add(
                I18n.format(
                    "wailareborn.rows.mode." + part.name()
                        .toLowerCase(Locale.ROOT)));
        } else if (line.row != null && fontRendererObj.getStringWidth(line.row.label()) > switchLeft() - PADDING - 16) {
            text.add(line.row.label());
        }
        if (text.isEmpty()) return;
        drawHoveringText(text, mouseX, mouseY, fontRendererObj);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
    }

    private void button(String text, int x, int y, int w, int mouseX, int mouseY, boolean active, boolean enabled) {
        Widgets.button(fontRendererObj, text, x, y, w, mouseX, mouseY, active, enabled);
    }

    private int tabWidth() {
        return (panelWidth - PADDING * 2 - 4) / 3;
    }

    private int tabX(Tab tab) {
        return PADDING + tab.ordinal() * (tabWidth() + 2);
    }

    private int footerWidth() {
        return tabWidth();
    }

    private int footerX(int index) {
        return PADDING + index * (footerWidth() + 2);
    }

    // Input

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        search.mouseClicked(mouseX, mouseY, button);
        search.setFocused(true);
        if (button != 0) return;
        for (Tab other : Tab.values()) {
            if (Widgets.over(tabX(other), 40, tabWidth(), mouseX, mouseY)
                && (other != Tab.SEEN || Preview.hasLastSeen())) {
                tab = other;
                refresh();
                preview();
                return;
            }
        }
        int footer = height - 19;
        if (Widgets.over(footerX(0), footer, footerWidth(), mouseX, mouseY)) {
            // The search still adds to the list.
            if (scanner != null) return;
            Rows.reset();
            message = null;
            refresh();
            preview();
        } else if (Widgets.over(footerX(1), footer, footerWidth(), mouseX, mouseY)) {
            if (scanner == null) scanner = new RowScanner();
        } else if (Widgets.over(footerX(2), footer, footerWidth(), mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        } else if (scrollBar.over(mouseX, mouseY)) {
            scrollBar.grab(height - Mouse.getEventY() * (float) height / mc.displayHeight);
        } else {
            Line line = lineAt(mouseX, mouseY);
            if (line != null) click(line, mouseX);
        }
    }

    private void click(Line line, int mouseX) {
        Mode mode = partAt(mouseX);
        if (mode != null) {
            setMode(line, mode);
            painting = mode;
        } else if (line.row == null) {
            if (!OPEN.remove(line.mod)) OPEN.add(line.mod);
            refresh();
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        scrollBar.release();
        painting = null;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollBar.by(wheel > 0 ? -LINE * 2 : LINE * 2);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (search.textboxKeyTyped(typedChar, keyCode)) {
            refresh();
            if (tab != Tab.SEEN) preview();
        }
    }
}
