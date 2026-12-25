package wailareborn.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.IConfigElement;
import wailareborn.Config;
import wailareborn.WailaReborn;

public class ConfigScreen extends GuiConfig {

    public ConfigScreen(GuiScreen parent) {
        super(parent, elements(), WailaReborn.MODID, false, false, "WailaReborn");
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static List<IConfigElement> elements() {
        List<IConfigElement> all = new ArrayList<>();
        all.addAll(new ConfigElement(Config.configuration.getCategory(Config.CLIENT)).getChildElements());
        all.add(new ConfigElement(Config.configuration.getCategory(Config.SERVER)));
        return all;
    }
}
