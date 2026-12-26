package wailareborn;

import java.io.File;
import java.util.List;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public class Config {

    public static final String CLIENT = "client";
    public static final String SERVER = "server";
    /** Settings of {@link BarStyle}. */
    public static final String BARS = "bars";

    public static final String[] THEMES = { "dark", "vanilla", "light", "neon" };
    public static final String[] ROTATIONS = { "spin", "static" };

    public static final String[] BORDERS = { "texture", "theme", "custom", "rainbow", "fire", "ice", "gold",
        "amethyst" };
    public static final String[] DIRECTIONS = { "diagonal", "vertical", "horizontal", "around" };
    public static final String[] APPEARANCES = { "grow", "fade", "slide", "drop", "unfold", "bounce" };
    public static final String[] CONTENT_ANIMATIONS = { "slide", "fade", "cascade", "none" };

    public static Configuration configuration;

    public static boolean enabled = true;
    public static String theme = "dark";
    public static float scale = 1f;
    public static float anchorX = 0.5f;
    public static float anchorY = 0.01f;
    public static boolean animations = true;
    public static String appearance = "grow";
    public static String contentAnimation = "slide";
    public static float animationSpeed = 1f;
    public static String borderMode = "texture";
    public static String borderDirection = "diagonal";
    /** RGB. */
    public static int borderColor1 = 0x7D9BFF, borderColor2 = 0xE66BFF;
    public static float borderWidth = 1f;
    public static float cornerRadius = -1f;
    public static float borderGlow = 3f;
    public static float backgroundTint = 0.2f;
    public static float backgroundOpacity = 1f;
    public static boolean separator = true;
    public static boolean modelFrame = true;
    public static int itemRows = 2;
    public static boolean showModel = true;
    public static int modelSize = 40;
    public static String blockRotation = "spin";
    public static boolean showFluids = true;
    public static boolean showEntities = true;
    public static boolean showModName = true;
    public static boolean showHarvest = true;
    public static boolean showBreakProgress = true;
    public static boolean showModInfo = true;
    public static float extraReach = 0f;
    public static boolean hideWaila = true;

    public static boolean sendInventories = true;
    public static boolean sendEffects = true;
    public static boolean sendAnimals = true;
    public static boolean sendNetworks = true;
    public static boolean sendThaumcraft = true;
    public static boolean sendBotania = true;
    public static boolean sendBloodMagic = true;

    public static void synchronizeConfiguration(File configFile) {
        configuration = new Configuration(configFile);
        read();
        save();
    }

    public static Property property(String category, String name) {
        return configuration.getCategory(category)
            .get(name);
    }

    /** Applies the value at once. Call {@link #save()} to keep it. */
    public static void set(String category, String name, String value) {
        property(category, name).set(value);
        read();
    }

    /**
     * Gives all other bars the look of this one.
     *
     * @param colors whether they get its colours too
     */
    public static void copyBar(String from, boolean colors) {
        List<String> source = BarStyle.settings(from, true, colors);
        for (String kind : BarStyle.kinds()) {
            if (kind.equals(from)) continue;
            List<String> names = BarStyle.settings(kind, true, colors);
            for (int i = 0; i < names.size(); i++) {
                property(BARS, names.get(i)).set(property(BARS, source.get(i)).getString());
            }
        }
        read();
    }

    /** Changes the same setting of all bars. */
    public static void setAllBars(String setting, String value) {
        for (String kind : BarStyle.kinds()) property(BARS, kind + "." + setting).set(value);
        read();
    }

    /** Puts everything but the colours back to the defaults. */
    public static void resetBarShapes() {
        for (String kind : BarStyle.kinds()) reset(BARS, BarStyle.settings(kind, true, false));
    }

    public static void resetBars() {
        for (String kind : BarStyle.kinds()) reset(BARS, BarStyle.settings(kind, true, true));
    }

    /** Puts the look and behaviour of the tooltip back to the defaults. Settings of the server stay. */
    public static void resetClient() {
        for (Property property : configuration.getCategory(CLIENT)
            .values()) {
            // setToDefault() would not mark the file as changed.
            property.set(property.getDefault());
        }
        resetBars();
    }

    /** Puts single settings back to their defaults. */
    public static void reset(String category, Iterable<String> names) {
        for (String name : names) {
            Property property = property(category, name);
            property.set(property.getDefault());
        }
        read();
    }

    /** @return RGB, or the fallback if the text is not like #12AB34 */
    public static int color(String text, int fallback) {
        try {
            return Integer.parseInt(text.replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void save() {
        if (configuration.hasChanged()) configuration.save();
    }

    private static void read() {
        Configuration c = configuration;
        enabled = c.getBoolean("enabled", CLIENT, true, "Show the tooltip");
        theme = c.getString("theme", CLIENT, "dark", "Look of the tooltip", THEMES);
        scale = c.getFloat("scale", CLIENT, 1f, 0.5f, 3f, "Size of the tooltip");
        anchorX = c.getFloat("anchorX", CLIENT, 0.5f, 0f, 1f, "Horizontal position, 0 is left and 1 is right");
        anchorY = c.getFloat("anchorY", CLIENT, 0.01f, 0f, 1f, "Vertical position, 0 is top and 1 is bottom");
        animations = c.getBoolean("animations", CLIENT, true, "Animate the tooltip");
        appearance = c.getString("appearance", CLIENT, "grow", "How the tooltip appears", APPEARANCES);
        contentAnimation = c.getString(
            "contentAnimation",
            CLIENT,
            "slide",
            "How the text changes when looking at something else",
            CONTENT_ANIMATIONS);
        animationSpeed = c.getFloat("animationSpeed", CLIENT, 1f, 0.25f, 3f, "Speed of appearing and changing");
        borderMode = c.getString("borderMode", CLIENT, "texture", "Colours of the border", BORDERS);
        borderDirection = c
            .getString("borderDirection", CLIENT, "diagonal", "Direction of the colours of the border", DIRECTIONS);
        borderColor1 = color(
            c.getString("borderColor1", CLIENT, "#7D9BFF", "First colour of the custom border"),
            0x7D9BFF);
        borderColor2 = color(
            c.getString("borderColor2", CLIENT, "#E66BFF", "Second colour of the custom border"),
            0xE66BFF);
        borderWidth = c.getFloat("borderWidth", CLIENT, 1f, 0f, 4f, "Width of the border");
        cornerRadius = c.getFloat(
            "cornerRadius",
            CLIENT,
            -1f,
            -1f,
            12f,
            "Roundness of the corners, negative for that of the theme");
        borderGlow = c.getFloat("borderGlow", CLIENT, 3f, 0f, 10f, "Size of the glow around the border");
        backgroundTint = c
            .getFloat("backgroundTint", CLIENT, 0.2f, 0f, 0.6f, "How much of the border colours the background gets");
        backgroundOpacity = c.getFloat("backgroundOpacity", CLIENT, 1f, 0f, 1f, "Opacity of the background");
        separator = c.getBoolean("separator", CLIENT, true, "Show a line below the name");
        modelFrame = c.getBoolean("modelFrame", CLIENT, true, "Show a border around the 3D model");
        itemRows = c.getInt("itemRows", CLIENT, 2, 1, 6, "Rows of items to show without the details key");
        showModel = c.getBoolean("showModel", CLIENT, true, "Show the 3D model");
        modelSize = c.getInt("modelSize", CLIENT, 40, 24, 96, "Size of the 3D model");
        blockRotation = c.getString("blockRotation", CLIENT, "spin", "Movement of block models", ROTATIONS);
        showFluids = c.getBoolean("showFluids", CLIENT, true, "Show fluid source blocks");
        showEntities = c.getBoolean("showEntities", CLIENT, true, "Show mobs and other entities");
        showModName = c.getBoolean("showModName", CLIENT, true, "Show which mod the block or mob is from");
        showHarvest = c.getBoolean("showHarvest", CLIENT, true, "Show the tool needed to harvest the block");
        showBreakProgress = c.getBoolean("showBreakProgress", CLIENT, true, "Show mining progress");
        showModInfo = c.getBoolean("showModInfo", CLIENT, true, "Show what other mods add to Waila, needs Waila");
        extraReach = c.getFloat("extraReach", CLIENT, 0f, 0f, 32f, "Look further than you can reach, in blocks");

        hideWaila = c.getBoolean("hideWaila", CLIENT, true, "Hide the tooltip of the original Waila while ours is on");

        BarStyle.read(c);

        sendInventories = c.getBoolean(
            "sendInventories",
            SERVER,
            true,
            "Let players see the contents of containers without opening them");
        sendEffects = c.getBoolean("sendEffects", SERVER, true, "Let players see potion effects of mobs");
        sendAnimals = c.getBoolean(
            "sendAnimals",
            SERVER,
            true,
            "Let players see whether animals look for a partner and when chickens lay an egg");
        sendNetworks = c.getBoolean(
            "sendNetworks",
            SERVER,
            true,
            "Let players see channels, energy, cells and crafting of ME networks");
        sendThaumcraft = c.getBoolean("sendThaumcraft", SERVER, true, "Show discovered aspects with revealing gear");
        sendBotania = c.getBoolean("sendBotania", SERVER, true, "Show Botania mana and device state");
        sendBloodMagic = c.getBoolean("sendBloodMagic", SERVER, true, "Show Blood Magic altar information");

        for (String category : new String[] { CLIENT, SERVER }) {
            c.setCategoryLanguageKey(category, "wailareborn.config." + category);
            for (Property property : c.getCategory(category)
                .values()) {
                property.setLanguageKey("wailareborn.config." + property.getName());
            }
        }
    }
}
