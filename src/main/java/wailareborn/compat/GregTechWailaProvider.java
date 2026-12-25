package wailareborn.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.api.interfaces.tileentity.IGregtechWailaProvider;
import gregtech.api.util.GTWaila;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.SpecialChars;
import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.client.KeyEvent;
import wailareborn.Config;
import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.LineElement;

/**
 * Shows the lines that GregTech multiblocks and their hatches add to Waila, such as the mode, parallels and efficiency.
 * Every machine writes its own lines, so new ones work without changes here. Only loaded together with GregTech and
 * Waila.
 */
public class GregTechWailaProvider implements IBlockProvider {

    @Override
    public void append(BlockContext context, Tooltip tooltip) {
        // Without data from the server the lines would be there, but wrong.
        if (!Config.showMachineInfo || !context.serverData.hasKey(GregTechWailaData.TAG)
            || !GregTechWailaData.isSupported(context.tile)) return;
        NBTTagCompound data = context.serverData.getCompoundTag(GregTechWailaData.TAG);
        IGregtechWailaProvider machine = (IGregtechWailaProvider) context.tile;
        IWailaDataAccessor accessor = new WailaAccessor(context, data);
        IWailaConfigHandler config = ConfigHandler.instance();

        List<String> lines = new ArrayList<>();
        machine.getWailaBody(context.stack, lines, accessor, config);
        if (machine.hasWailaAdvancedBody(context.stack, accessor, config)) {
            if (KeyEvent.key_show_advanced.getIsKeyPressed()) {
                machine.getWailaAdvancedBody(context.stack, lines, accessor, config);
            } else {
                lines.add(
                    EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                        "hud.msg.holdkeymoreinfo",
                        GameSettings.getKeyDisplayString(KeyEvent.key_show_advanced.getKeyCode())));
            }
        }

        // The usual recipe bar is dropped, because we have our own. The text of an idle machine is not a bar and stays.
        String recipe = GTWaila.getMachineProgressString(
            data.getBoolean("isActive"),
            data.getBoolean("isAllowedToWork"),
            data.getInteger("maxProgress"),
            data.getInteger("progress"));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.equals(recipe) && SpecialChars.patternRender.matcher(line)
                .find()) continue;
            append(line, "machine" + i, tooltip);
        }
    }

    /** Translates the markup of Waila for icons and bars. */
    private static void append(String line, String key, Tooltip tooltip) {
        LineElement element = new LineElement();
        boolean empty = true;
        int end = 0;
        Matcher matcher = SpecialChars.patternRender.matcher(line);
        while (matcher.find()) {
            String text = clean(line.substring(end, matcher.start()));
            element.text(text);
            empty &= text.trim()
                .isEmpty();
            end = matcher.end();

            String[] args = matcher.group("args")
                .split(SpecialChars.WailaRendererComma);
            switch (matcher.group("name")) {
                case "waila.stack":
                    ItemStack stack = stack(args);
                    if (stack != null) {
                        element.icon(stack);
                        empty = false;
                    }
                    break;
                case "waila.bar":
                    if (args.length > 3) {
                        // Arguments are the label, the upper and lower colour, and the progress.
                        tooltip.add(
                            new BarElement(key, Float.parseFloat(args[3]), Integer.parseInt(args[1]), args[0])
                                .withoutTrail());
                    }
                    break;
                default:
            }
        }
        String text = clean(line.substring(end));
        element.text(text);
        empty &= text.trim()
            .isEmpty();
        if (!empty) tooltip.add(element);
    }

    /** Arguments are the registry, where 0 is blocks and 1 is items, then the name, the amount and the damage. */
    private static ItemStack stack(String[] args) {
        if (args.length < 4 || !"1".equals(args[0])) return null;
        Item item = (Item) Item.itemRegistry.getObject(args[1]);
        return item == null ? null : new ItemStack(item, 1, Integer.parseInt(args[3]));
    }

    private static String clean(String text) {
        text = text.replace(SpecialChars.TAB, "  ");
        text = SpecialChars.patternWaila.matcher(text)
            .replaceAll("");
        return SpecialChars.patternIcon.matcher(text)
            .replaceAll("");
    }
}
