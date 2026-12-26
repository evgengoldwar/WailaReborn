package wailareborn.client;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.IFluidBlock;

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

    /** What a tooltip is about. Each has its own list of rows. */
    public enum Kind {
        BLOCK,
        MOB,
        FLUID
    }

    public enum Mode {
        SHOW,
        /** Only while the details key is held. Keep this name for saved row settings. */
        SHIFT,
        HIDE
    }

    /** Saved as it is, so the names of the fields are part of the file format. */
    public static final class Row {

        public Kind kind;
        public String id;
        /** Id of the mod that the row is from. */
        public String mod;
        private String label;
        /** Text of the row in the preview. Null for our own rows. */
        public String sample;
        public Mode mode;
        private Mode standard;
        /** Rows with a smaller number are higher up. Null until the player moves the row. */
        private Double rank;
        /** Used without a rank. Not saved, so that it can change between versions. */
        private transient double standardRank = OTHER_RANK;

        private double rank() {
            return rank == null ? standardRank : rank;
        }

        public String label() {
            return isOurs() ? I18n.format("wailareborn.row." + id) : label;
        }

        public boolean isOurs() {
            return OURS.equals(mod);
        }

        /** Where the row is in the list of the settings: a section of ours or the id of a mod. */
        public String group() {
            return isOurs() ? sectionOf(id) : mod;
        }

        public boolean isChanged() {
            return mode != standard || rank != null;
        }
    }

    public static final String OURS = "wailareborn";
    /**
     * From top to bottom. Each has a name in the language files and an example in {@link Samples}. Those with a plus
     * came later. They are squeezed in between, so that the others stay where players have moved something next to
     * them.
     */
    private static final String[] BLOCK_ROWS = { "fluids", "energy", "+aeNetwork", "+channels", "+aeEnergy", "+aeUsage",
        "+cells", "+cellTypes", "+cellSlots", "+crafting", "+cpu", "+jobs", "+node", "+vis", "+aspects", "+mana",
        "+manaState", "+altarTier", "+lifeEssence", "+altarProgress", "problems", "recipe", "machine", "furnace",
        "fuel", "growth", "+growthTime", "+growthProblem", "redstone", "spawner", "items", "slots", "brewing",
        "music" };
    private static final String[] MOB_ROWS = { "frame", "health", "armor", "profession", "horse", "owner", "baby",
        "+breeding", "+food", "+egg", "equipment", "effects" };
    private static final String[] FLUID_ROWS = { "temperature", "density", "viscosity", "light" };
    /** Some mods write free text, which must not fill the list without end. */
    private static final int MAX_PER_MOD = 250;
    private static final int SAVE_INTERVAL = 600;
    /** Rows of other mods are below ours and keep the order in which their mod wrote them. */
    private static final double OTHER_RANK = 100000;
    private static final int RANK_STEP = 1000, SMALL_STEP = 10;

    /** Only with the details key until the player decides otherwise. */
    private static final Set<String> DETAILS = new HashSet<>(
        Arrays.asList("density", "viscosity", "light", "aeUsage", "cellTypes", "cpu", "egg", "manaState"));

    /** Our own rows are in several sections, to make them easy to find. */
    public static final String MACHINES = OURS + ":machines", PLANTS = OURS + ":plants", ANIMALS = OURS + ":animals",
        NETWORK = OURS + ":network", THAUMCRAFT = OURS + ":thaumcraft", BOTANIA = OURS + ":botania",
        BLOOD_MAGIC = OURS + ":bloodMagic";
    private static final List<String> SECTIONS = Arrays
        .asList(OURS, MACHINES, PLANTS, ANIMALS, NETWORK, THAUMCRAFT, BOTANIA, BLOOD_MAGIC);

    private static final Map<Kind, Map<String, Row>> ROWS = new EnumMap<>(Kind.class);
    private static final Map<Class<?>, String> OWNERS = new HashMap<>();
    private static boolean changed;
    private static int sinceSave;
    /** Row that the mouse is over in the settings. It is always drawn, so that one can see what it is. */
    private static Row highlighted;

    private Rows() {}

    // List

    public static Collection<Row> all(Kind kind) {
        load();
        return ROWS.get(kind)
            .values();
    }

    /** @return null if there is no such row */
    public static Row get(Kind kind, String id) {
        load();
        return ROWS.get(kind)
            .get(id);
    }

    public static Kind kindOf(Block block) {
        return block instanceof BlockLiquid || block instanceof IFluidBlock ? Kind.FLUID : Kind.BLOCK;
    }

    /** Sorts from top to bottom. Rows that were never moved keep their order among each other. */
    public static void sort(List<Row> rows) {
        rows.sort(Comparator.comparingDouble(Row::rank));
    }

    /**
     * Moves a row to another place.
     *
     * @param rows  part of the list, sorted
     * @param index where the row shall be in this part
     */
    public static void move(List<Row> rows, Row row, int index) {
        List<Row> sorted = new ArrayList<>(rows);
        sorted.remove(row);
        sorted.add(index, row);
        double above = index > 0 ? sorted.get(index - 1)
            .rank() : Double.NEGATIVE_INFINITY;
        double below = index + 1 < sorted.size() ? sorted.get(index + 1)
            .rank() : Double.POSITIVE_INFINITY;
        if (index == 0) {
            row.rank = below == Double.POSITIVE_INFINITY ? row.rank() : below - 1;
        } else if (below == Double.POSITIVE_INFINITY) {
            row.rank = above + 1;
        } else if (above + 0.001 < below) {
            row.rank = (above + below) / 2;
        } else {
            // No room between two rows that were never moved, so everything below makes some.
            row.rank = above + 1;
            for (int i = index + 1; i < sorted.size(); i++) {
                Row next = sorted.get(i);
                double previous = sorted.get(i - 1)
                    .rank();
                if (next.rank() > previous) break;
                next.rank = previous + 1;
            }
        }
        changed = true;
    }

    /**
     * Adds a row to the list if it is new.
     *
     * @param sample   text for the preview, may have formatting codes
     * @param standard what happens to the row until the player decides otherwise
     */
    public static void learn(Kind kind, String id, String mod, String label, String sample, Mode standard) {
        load();
        Map<String, Row> rows = ROWS.get(kind);
        if (rows.containsKey(id)) return;
        int count = 0;
        for (Row row : rows.values()) if (row.mod.equals(mod)) count++;
        if (count >= MAX_PER_MOD) return;
        Row row = new Row();
        row.kind = kind;
        row.id = id;
        row.mod = mod;
        row.label = label;
        row.sample = sample;
        row.mode = row.standard = standard;
        rows.put(id, row);
        changed = true;
    }

    public static void setMode(Row row, Mode mode) {
        if (row.mode == mode) return;
        row.mode = mode;
        changed = true;
    }

    /** Forgets all decisions about one kind and the rows that other mods have there. */
    public static void reset(Kind kind) {
        load();
        addOurs(kind);
        changed = true;
    }

    private static String sectionOf(String id) {
        switch (id) {
            case "energy":
            case "problems":
            case "recipe":
            case "machine":
                return MACHINES;
            case "growth":
            case "growthTime":
            case "growthProblem":
                return PLANTS;
            case "baby":
            case "breeding":
            case "food":
            case "egg":
                return ANIMALS;
            case "node":
            case "vis":
            case "aspects":
                return THAUMCRAFT;
            case "mana":
            case "manaState":
                return BOTANIA;
            case "altarTier":
            case "lifeEssence":
            case "altarProgress":
                return BLOOD_MAGIC;
            case "aeNetwork":
            case "channels":
            case "aeEnergy":
            case "aeUsage":
            case "cells":
            case "cellTypes":
            case "cellSlots":
            case "crafting":
            case "cpu":
            case "jobs":
                return NETWORK;
            default:
                return OURS;
        }
    }

    /** Ours first, the others by name. */
    public static int compareGroups(String a, String b) {
        int first = SECTIONS.indexOf(a), second = SECTIONS.indexOf(b);
        if (first >= 0 && second >= 0) return first - second;
        if (first >= 0 || second >= 0) return first >= 0 ? -1 : 1;
        return modName(a).compareToIgnoreCase(modName(b));
    }

    /** @param mod id of a mod or one of our sections */
    public static String modName(String mod) {
        if (OURS.equals(mod)) return I18n.format("wailareborn.rows.ours");
        if (SECTIONS.contains(mod)) {
            return I18n.format("wailareborn.rows.section." + mod.substring(OURS.length() + 1));
        }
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
    public static List<Element> visible(Kind kind, List<Element> elements, List<String> ids) {
        List<Integer> order = new ArrayList<>(elements.size());
        for (int i = 0; i < elements.size(); i++) order.add(i);
        order.sort(Comparator.comparingDouble(i -> rank(get(kind, ids.get(i)))));

        List<Element> visible = new ArrayList<>(elements.size() + 1);
        int more = 0;
        boolean details = DetailsKey.held();
        for (int i : order) {
            Row row = get(kind, ids.get(i));
            Mode mode = row == null ? Mode.SHOW : row.mode;
            boolean shown = mode == Mode.SHOW || mode == Mode.SHIFT && details;
            if (row != null && row == highlighted) {
                visible.add(new HighlightElement(elements.get(i), !shown));
            } else if (shown) {
                visible.add(elements.get(i));
            } else if (mode == Mode.SHIFT) {
                more++;
            }
        }
        if (more > 0) {
            String hint = I18n.format("wailareborn.rows.more", DetailsKey.label(), more);
            visible.add(new TextElement(EnumChatFormatting.DARK_GRAY + hint, null, 0));
        }
        return visible;
    }

    private static double rank(Row row) {
        return row == null ? OTHER_RANK : row.rank();
    }

    public static void highlight(Row row) {
        highlighted = row;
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
        List<Row> rows = new ArrayList<>();
        for (Map<String, Row> kind : ROWS.values()) rows.addAll(kind.values());
        try {
            String json = new GsonBuilder().setPrettyPrinting()
                .create()
                .toJson(rows);
            Files.write(file().toPath(), json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Errors.report("saving rows", e);
        }
    }

    private static void load() {
        if (!ROWS.isEmpty()) return;
        for (Kind kind : Kind.values()) addOurs(kind);
        File file = file();
        if (!file.exists()) return;
        try {
            String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            Row[] saved = new GsonBuilder().create()
                .fromJson(json, Row[].class);
            if (saved == null) return;
            for (Row row : saved) {
                if (row == null || row.id == null || row.mod == null || row.mode == null) continue;
                // Files from before there was a list for each kind.
                Kind kind = row.kind == null ? kindOfOurs(row.id) : row.kind;
                Map<String, Row> rows = ROWS.get(kind);
                if (row.isOurs()) {
                    Row ours = rows.get(row.id);
                    if (ours == null) continue;
                    ours.mode = row.mode;
                    ours.rank = row.rank;
                } else {
                    row.kind = kind;
                    if (row.standard == null) row.standard = Mode.SHOW;
                    if (row.label == null) row.label = row.id;
                    if (row.sample == null) row.sample = row.label;
                    rows.put(row.id, row);
                }
            }
        } catch (IOException | JsonParseException e) {
            Errors.report("reading " + file, e);
        }
    }

    private static Kind kindOfOurs(String id) {
        for (Kind kind : Kind.values()) if (ROWS.get(kind)
            .containsKey(id)) return kind;
        return Kind.BLOCK;
    }

    /** Replaces the list with only our own rows. */
    private static void addOurs(Kind kind) {
        Map<String, Row> rows = new LinkedHashMap<>();
        String[] ids = kind == Kind.BLOCK ? BLOCK_ROWS : kind == Kind.MOB ? MOB_ROWS : FLUID_ROWS;
        double rank = 0;
        for (String id : ids) {
            if (id.startsWith("+")) {
                id = id.substring(1);
                rank += SMALL_STEP;
            } else {
                rank = Math.floor(rank / RANK_STEP) * RANK_STEP + RANK_STEP;
            }
            String section = sectionOf(id);
            if (section.equals(NETWORK) && !Loader.isModLoaded("appliedenergistics2")) continue;
            if (section.equals(THAUMCRAFT) && !Loader.isModLoaded("Thaumcraft")) continue;
            if (section.equals(BOTANIA) && !Loader.isModLoaded("Botania")) continue;
            if (section.equals(BLOOD_MAGIC) && !Loader.isModLoaded("AWWayofTime")) continue;
            rows.put(id, ours(kind, id, DETAILS.contains(id) ? Mode.SHIFT : Mode.SHOW, rank));
        }
        // Belongs to the end, like in the tooltips of items.
        if (kind != Kind.MOB) rows.put("registry", ours(kind, "registry", Mode.SHOW, OTHER_RANK * 2));
        ROWS.put(kind, rows);
    }

    private static Row ours(Kind kind, String id, Mode mode, double rank) {
        Row row = new Row();
        row.kind = kind;
        row.id = id;
        row.mod = OURS;
        row.mode = row.standard = mode;
        row.standardRank = rank;
        return row;
    }

    private static File file() {
        return new File(
            Config.configuration.getConfigFile()
                .getParentFile(),
            "wailareborn-rows.json");
    }
}
