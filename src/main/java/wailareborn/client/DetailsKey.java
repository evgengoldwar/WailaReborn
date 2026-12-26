package wailareborn.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import cpw.mods.fml.client.registry.ClientRegistry;

/** Details in the HUD and its live previews. An unassigned binding leaves both Shift keys free for sneaking. */
public final class DetailsKey {

    private static final KeyBinding KEY = new KeyBinding(
        "key.wailareborn.details",
        Keyboard.KEY_NONE,
        "key.categories.wailareborn");

    private DetailsKey() {}

    static void register() {
        ClientRegistry.registerKeyBinding(KEY);
    }

    /** Read the physical key, since a settings screen stops Minecraft from updating key bindings. */
    public static boolean held() {
        int code = KEY.getKeyCode();
        if (code == Keyboard.KEY_NONE) return GuiScreen.isShiftKeyDown();
        if (code < 0) {
            int button = code + 100;
            return button >= 0 && button < Mouse.getButtonCount() && Mouse.isButtonDown(button);
        }
        return code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    public static String label() {
        int code = KEY.getKeyCode();
        return code == Keyboard.KEY_NONE ? "Shift" : GameSettings.getKeyDisplayString(code);
    }
}
