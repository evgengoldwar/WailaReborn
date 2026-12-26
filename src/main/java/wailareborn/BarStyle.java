package wailareborn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

/** Look of one kind of progress bar. Read from the config, where every kind has its own settings. */
public final class BarStyle {

    public static final String[] STYLES = { "classic", "flat", "segments", "stripes", "neon", "wave", "pixel", "line" };
    public static final String[] COLORS = { "auto", "custom", "gradient", "level", "rainbow" };
    public static final String[] LABELS = { "center", "left", "right", "hidden" };
    public static final String[] NUMBERS = { "comma", "dot", "space", "plain", "short", "scientific", "hex" };
    private static final List<String> WITH_NUMBERS = Arrays
        .asList("energy", "fluids", "network", "cells", "vis", "mana", "lifeEssence", "mods");

    private static final int HEIGHT = 13, OLD_HEIGHT = 11;
    /** Bars of other mods. */
    private static final String OTHER = "mods";
    /** Name of each kind with its first and second colour, in the order of the settings. */
    private static final Map<String, int[]> KINDS = new LinkedHashMap<>();
    static {
        KINDS.put("energy", new int[] { 0xE8B923, 0xFF6A2A });
        KINDS.put("recipe", new int[] { 0x3FA9F5, 0x7B5CFF });
        KINDS.put("fluids", new int[] { 0x3F76E4, 0x3FE0D0 });
        KINDS.put("fuel", new int[] { 0xFF7A2F, 0xFFD23F });
        KINDS.put("brewing", new int[] { 0xB65CFF, 0xFF5CC8 });
        KINDS.put("growth", new int[] { 0xC9A227, 0x5BC236 });
        KINDS.put("health", new int[] { 0xE5383B, 0x4CC94A });
        KINDS.put("age", new int[] { 0x6FC3E8, 0x5BE06B });
        KINDS.put("breeding", new int[] { 0xFF7DB0, 0xFF4D6D });
        KINDS.put("network", new int[] { 0x9B6BFF, 0x5CC8FF });
        KINDS.put("channels", new int[] { 0x4CC94A, 0xE5383B });
        KINDS.put("cells", new int[] { 0x4CC94A, 0xE5383B });
        KINDS.put("crafting", new int[] { 0x3FA9F5, 0x5BE06B });
        KINDS.put("vis", new int[] { 0xAE82FF, 0x73E2F8 });
        KINDS.put("mana", new int[] { 0x37BFFF, 0x54F2C2 });
        KINDS.put("lifeEssence", new int[] { 0xDC3254, 0xFF9856 });
        KINDS.put(OTHER, new int[] { 0xD13A30, 0xF2C230 });
    }
    private static final String[] SHAPE = { "style", "size", "radius", "background", "label", "numbers" };
    private static final String[] PAINT = { "colors", "color1", "color2" };

    private static final Map<String, BarStyle> CURRENT = new LinkedHashMap<>();

    public final String style;
    public final String colors;
    /** RGB. */
    public final int color1, color2;
    public final int height;
    /** Negative for what fits to the style. */
    public final float radius;
    /** Opacity of the empty part, 0..1. */
    public final float background;
    public final String label;
    /** How large numbers are written. */
    public final String numbers;

    private BarStyle(String style, String colors, int color1, int color2, int height, float radius, float background,
        String label, String numbers) {
        this.style = style;
        this.colors = colors;
        this.color1 = color1;
        this.color2 = color2;
        this.height = height;
        this.radius = radius;
        this.background = background;
        this.label = label;
        this.numbers = numbers;
    }

    /** Small example of another style in the same colours. */
    public BarStyle example(String style) {
        return new BarStyle(style, colors, color1, color2, 9, radius, background, "hidden", numbers);
    }

    /** @return whether the text of this kind of bar has numbers that can be written in different ways */
    public static boolean hasNumbers(String kind) {
        return WITH_NUMBERS.contains(kind);
    }

    public boolean hasLabel() {
        return !label.equals("hidden");
    }

    public static List<String> kinds() {
        return new ArrayList<>(KINDS.keySet());
    }

    /** @return RGB of a bar whose colour does not depend on anything */
    public static int standardColor(String kind) {
        return KINDS.get(kind)[0];
    }

    /** @param kind one of {@link #kinds()} */
    public static BarStyle get(String kind) {
        return CURRENT.get(kind);
    }

    /** @param key identifies the bar within the tooltip */
    public static BarStyle of(String key) {
        return CURRENT.get(kindOf(key));
    }

    private static String kindOf(String key) {
        if (key.startsWith("sample.")) key = key.substring(7);
        if (key.startsWith("tank")) return "fluids";
        if (key.startsWith("tc.vis.")) return "vis";
        switch (key) {
            case "eu":
                return "energy";
            case "water":
            case "cauldron":
                return "fluids";
            case "animal.age":
                return "age";
            case "animal.breeding":
                return "breeding";
            case "ae.energy":
                return "network";
            case "ae.channels":
                return "channels";
            case "ae.cells":
                return "cells";
            case "ae.crafting":
                return "crafting";
            default:
                return KINDS.containsKey(key) ? key : OTHER;
        }
    }

    /** @return names of the settings of one kind of bar */
    public static List<String> settings(String kind, boolean shape, boolean paint) {
        List<String> names = new ArrayList<>();
        if (shape) for (String setting : SHAPE) names.add(kind + "." + setting);
        if (paint) for (String setting : PAINT) names.add(kind + "." + setting);
        return names;
    }

    static void read(Configuration c) {
        for (Map.Entry<String, int[]> kind : KINDS.entrySet()) {
            String prefix = kind.getKey() + ".";
            // Files from when the bars were lower. Only a height that the player has chosen is kept.
            Property old = c.getCategory(Config.BARS)
                .remove(prefix + "height");
            int height = old == null ? OLD_HEIGHT : old.getInt(OLD_HEIGHT);
            if (height != OLD_HEIGHT) c.get(Config.BARS, prefix + "size", HEIGHT)
                .set(height);
            int first = kind.getValue()[0], second = kind.getValue()[1];
            CURRENT.put(
                kind.getKey(),
                new BarStyle(
                    c.getString(prefix + "style", Config.BARS, "classic", "Look of the bar", STYLES),
                    c.getString(prefix + "colors", Config.BARS, "auto", "Where the colours are from", COLORS),
                    Config.color(
                        c.getString(prefix + "color1", Config.BARS, String.format("#%06X", first), "First colour"),
                        first),
                    Config.color(
                        c.getString(prefix + "color2", Config.BARS, String.format("#%06X", second), "Second colour"),
                        second),
                    c.getInt(prefix + "size", Config.BARS, HEIGHT, 5, 18, "Height of the bar"),
                    c.getFloat(
                        prefix + "radius",
                        Config.BARS,
                        -1f,
                        -1f,
                        9f,
                        "Roundness of the corners, negative for that of the style"),
                    c.getFloat(prefix + "background", Config.BARS, 0.55f, 0f, 1f, "Opacity of the empty part"),
                    c.getString(prefix + "label", Config.BARS, "center", "Place of the text", LABELS),
                    c.getString(prefix + "numbers", Config.BARS, "comma", "How large numbers are written", NUMBERS)));
        }
    }
}
