package wailareborn.client;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import wailareborn.Config;
import wailareborn.Errors;
import wailareborn.api.Element;
import wailareborn.client.element.HighlightElement;
import wailareborn.client.element.TextElement;

/**
 * Every kind of row that a tooltip can have, and whether the player wants to see it. Our own rows are known from the
 * start, those of other mods are added when they are seen or when the settings search for them.
 */
public final class Rows {

    public enum Mode {
        SHOW,
        /** Only while shift is held. */
        SHIFT,
        HIDE
    }

    /** Saved as it is, so the names of the fields are part of the file format. */
    public static final class Row {

        public String id;
        /** Id of the mod that the row is from. */
        public String mod;
        private String label;
        /** Text of the row in the preview. Null for our own rows. */
        public String sample;
        public Mode mode;
        private Mode standard;

        public String label() {
            return isOurs() ? I18n.format("wailareborn.row." + id) : label;
        }

        public boolean isOurs() {
            return OURS.equals(mod);
        }

        public boolean isChanged() {
            return mode != standard;
        }
    }

    public static final String OURS = "wailareborn";
    /** In the order of the settings. Each has a name in the language files and an example in {@link Samples}. */
    private static final String[] OUR_ROWS = { "fluids", "energy", "recipe", "machine", "furnace", "fuel", "items",
        "slots", "growth", "redstone", "spawner", "brewing", "music", "registry", "health", "armor", "equipment",
        "effects", "profession", "horse", "owner", "baby", "frame" };
    /** Some mods write free text, which must not fill the list without end. */
    private static final int MAX_PER_MOD = 250;
    private static final int SAVE_INTERVAL = 600;

    private static final Map<String, Row> ROWS = new LinkedHashMap<>();
    private static final Map<Class<?>, String> OWNERS = new HashMap<>();
    private static boolean changed;
    private static int sinceSave;
    /** Row that the mouse is over in the settings. It is always drawn, so that one can see what it is. */
    private static String highlighted;

    private Rows() {}

    // List

    public static Collection<Row> all() {
        load();
        return ROWS.values();
    }

    public static Row get(String id) {
        load();
        return ROWS.get(id);
    }

    /**
     * Adds a row to the list if it is new.
     *
     * @param sample   text for the preview, may have formatting codes
     * @param standard what happens to the row until the player decides otherwise
     */
    public static void learn(String id, String mod, String label, String sample, Mode standard) {
        load();
        if (ROWS.containsKey(id)) return;
        int count = 0;
        for (Row row : ROWS.values()) if (row.mod.equals(mod)) count++;
        if (count >= MAX_PER_MOD) return;
        Row row = new Row();
        row.id = id;
        row.mod = mod;
        row.label = label;
        row.sample = sample;
        row.mode = row.standard = standard;
        ROWS.put(id, row);
        changed = true;
    }

    public static void setMode(Row row, Mode mode) {
        if (row.mode == mode) return;
        row.mode = mode;
        changed = true;
    }

    /** Forgets all decisions and the rows of other mods. */
    public static void reset() {
        ROWS.clear();
        addOurs();
        changed = true;
    }

    public static String modName(String mod) {
        if (OURS.equals(mod)) return I18n.format("wailareborn.rows.ours");
        ModContainer container = Loader.instance()
            .getIndexedModList()
            .get(mod);
        return container == null ? mod : container.getName();
    }

    /** @return id of the mod that a class belongs to */
    public static String modOf(Class<?> type) {
        return OWNERS.computeIfAbsent(type, Rows::findMod);
    }

    private static String findMod(Class<?> type) {
        String name = type.getName();
        if (name.startsWith("mcp.mobius.waila.")) return "Waila";
        int dot = name.lastIndexOf('.');
        String location = dot < 0 ? "" : name.substring(0, dot);
        String best = "Waila";
        int bestLength = -1;
        // Several mods can be in one file, then the one with the most similar name of its classes is right.
        for (ModContainer mod : Loader.instance()
            .getActiveModList()) {
            if (mod.getMod() == null || !mod.getOwnedPackages()
                .contains(location)) continue;
            String main = mod.getMod()
                .getClass()
                .getName();
            int length = 0;
            while (length < Math.min(main.length(), name.length()) && main.charAt(length) == name.charAt(length)) {
                length++;
            }
            if (length > bestLength) {
                bestLength = length;
                best = mod.getModId();
            }
        }
        return best;
    }

    /** @return id of the mod with the given resources, or the domain itself */
    static String modOfDomain(String domain) {
        for (ModContainer mod : Loader.instance()
            .getActiveModList()) {
            if (mod.getModId()
                .equalsIgnoreCase(domain)) return mod.getModId();
        }
        return domain;
    }

    // Tooltip

    /** @param ids id of the row that each element belongs to */
    public static List<Element> visible(List<Element> elements, List<String> ids) {
        List<Element> visible = new ArrayList<>(elements.size() + 1);
        int more = 0;
        boolean shift = GuiScreen.isShiftKeyDown();
        for (int i = 0; i < elements.size(); i++) {
            String id = ids.get(i);
            Row row = get(id);
            Mode mode = row == null ? Mode.SHOW : row.mode;
            boolean shown = mode == Mode.SHOW || mode == Mode.SHIFT && shift;
            if (id.equals(highlighted)) {
                visible.add(new HighlightElement(elements.get(i), !shown));
            } else if (shown) {
                visible.add(elements.get(i));
            } else if (mode == Mode.SHIFT) {
                more++;
            }
        }
        if (more > 0) {
            String hint = I18n.format("wailareborn.rows.more", more);
            visible.add(new TextElement(EnumChatFormatting.DARK_GRAY + hint, null, 0));
        }
        return visible;
    }

    public static void highlight(Row row) {
        highlighted = row == null ? null : row.id;
    }

    // File

    /** Call every tick. New rows are not worth writing the file at once. */
    static void tick() {
        if (++sinceSave >= SAVE_INTERVAL) save();
    }

    public static void save() {
        sinceSave = 0;
        if (!changed) return;
        changed = false;
        try {
            String json = new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(ROWS.values());
            Files.write(file().toPath(), json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Errors.report("saving rows", e);
        }
    }

    private static void load() {
        if (!ROWS.isEmpty()) return;
        addOurs();
        File file = file();
        if (!file.exists()) return;
        try {
            String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            Row[] saved = new GsonBuilder().create()
                .fromJson(json, Row[].class);
            if (saved == null) return;
            for (Row row : saved) {
                if (row == null || row.id == null || row.mod == null || row.mode == null) continue;
                if (row.isOurs()) {
                    Row ours = ROWS.get(row.id);
                    if (ours != null) ours.mode = row.mode;
                } else {
                    if (row.standard == null) row.standard = Mode.SHOW;
                    if (row.label == null) row.label = row.id;
                    if (row.sample == null) row.sample = row.label;
                    ROWS.put(row.id, row);
                }
            }
        } catch (IOException | JsonParseException e) {
            Errors.report("reading " + file, e);
        }
    }

    private static void addOurs() {
        for (String id : OUR_ROWS) {
            Row row = new Row();
            row.id = id;
            row.mod = OURS;
            row.mode = row.standard = Mode.SHOW;
            ROWS.put(id, row);
        }
    }

    private static File file() {
        return new File(
            Config.configuration.getConfigFile()
                .getParentFile(),
            "wailareborn-rows.json");
    }
}
