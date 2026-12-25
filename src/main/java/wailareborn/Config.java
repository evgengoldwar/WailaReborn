package wailareborn;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public class Config {

    public static final String CLIENT = "client";
    public static final String SERVER = "server";

    public static final String[] THEMES = { "dark", "vanilla", "light", "neon" };
    public static final String[] ROTATIONS = { "spin", "static" };

    public static Configuration configuration;

    public static boolean enabled = true;
    public static String theme = "dark";
    public static float scale = 1f;
    public static float anchorX = 0.5f;
    public static float anchorY = 0.01f;
    public static boolean animations = true;
    public static boolean showModel = true;
    public static int modelSize = 40;
    public static String blockRotation = "spin";
    public static boolean showFluids = true;
    public static boolean showEntities = true;
    public static boolean showModName = true;
    public static boolean showHarvest = true;
    public static boolean showBreakProgress = true;
    public static boolean showMachineInfo = true;
    public static float extraReach = 0f;
    public static boolean hideWaila = true;

    public static boolean sendInventories = true;
    public static boolean sendEffects = true;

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

    /** Puts the look and behaviour of the tooltip back to the defaults. Settings of the server stay. */
    public static void resetClient() {
        for (Property property : configuration.getCategory(CLIENT)
            .values()) {
            // setToDefault() would not mark the file as changed.
            property.set(property.getDefault());
        }
        read();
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
        showModel = c.getBoolean("showModel", CLIENT, true, "Show the 3D model");
        modelSize = c.getInt("modelSize", CLIENT, 40, 24, 96, "Size of the 3D model");
        blockRotation = c.getString("blockRotation", CLIENT, "spin", "Movement of block models", ROTATIONS);
        showFluids = c.getBoolean("showFluids", CLIENT, true, "Show fluid source blocks");
        showEntities = c.getBoolean("showEntities", CLIENT, true, "Show mobs and other entities");
        showModName = c.getBoolean("showModName", CLIENT, true, "Show which mod the block or mob is from");
        showHarvest = c.getBoolean("showHarvest", CLIENT, true, "Show the tool needed to harvest the block");
        showBreakProgress = c.getBoolean("showBreakProgress", CLIENT, true, "Show mining progress");
        showMachineInfo = c.getBoolean(
            "showMachineInfo",
            CLIENT,
            true,
            "Show what GregTech multiblocks and their hatches tell about themselves, needs Waila");
        extraReach = c.getFloat("extraReach", CLIENT, 0f, 0f, 32f, "Look further than you can reach, in blocks");

        hideWaila = c.getBoolean("hideWaila", CLIENT, true, "Hide the tooltip of the original Waila while ours is on");

        sendInventories = c.getBoolean(
            "sendInventories",
            SERVER,
            true,
            "Let players see the contents of containers without opening them");
        sendEffects = c.getBoolean("sendEffects", SERVER, true, "Let players see potion effects of mobs");

        for (String category : new String[] { CLIENT, SERVER }) {
            c.setCategoryLanguageKey(category, "wailareborn.config." + category);
            for (Property property : c.getCategory(category)
                .values()) {
                property.setLanguageKey("wailareborn.config." + property.getName());
            }
        }
    }
}
