package wailareborn.client;

import java.util.Arrays;

import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import wailareborn.api.Tooltip;
import wailareborn.client.element.FluidElement;
import wailareborn.client.element.FurnaceElement;
import wailareborn.client.element.MachineElement;
import wailareborn.client.element.ToolsElement;
import wailareborn.client.provider.FluidBlockProvider;

/** Examples of rows for the preview in the settings. */
final class Samples {

    private Samples() {}

    static void add(Rows.Row row, Tooltip tooltip) {
        tooltip.row(row.id);
        if (!row.isOurs()) {
            tooltip.text(row.sample);
            return;
        }
        switch (row.id) {
            case "fluids":
                tooltip.add(FluidElement.tank("sample.water", new FluidStack(FluidRegistry.WATER, 24000), 64000));
                break;
            case "energy":
                tooltip.bar("sample.energy", 0.6f, 0xE8B923, "314.57k / 524.28k EU");
                break;
            case "problems":
                tooltip.add(new ToolsElement(tr("problems"), HarvestTool.maintenance(0b101001)));
                break;
            case "recipe":
                tooltip.bar("sample.recipe", 0.3f, 0x3FA9F5, tr("recipe") + ": 3.0 / " + seconds("10.0"));
                break;
            case "machine":
                ItemStack[] inputs = { new ItemStack(Items.iron_ingot, 16), new ItemStack(Items.redstone, 4), null };
                tooltip.add(
                    new MachineElement(
                        Arrays.asList(new ItemStack(Items.repeater)),
                        null,
                        inputs,
                        new ItemStack[] { new ItemStack(Items.compass, 2) },
                        0.3f));
                break;
            case "furnace":
                ItemStack[] slots = { new ItemStack(Blocks.iron_ore, 12), new ItemStack(Items.coal, 7),
                    new ItemStack(Items.iron_ingot, 3) };
                tooltip.add(new FurnaceElement(slots, 0.6f));
                break;
            case "fuel":
                tooltip.bar("sample.fuel", 0.7f, 0xFF7A2F, tr("fuel") + ": " + seconds("56"));
                break;
            case "items":
                tooltip.items(
                    Arrays.asList(
                        new ItemStack(Blocks.cobblestone, 128),
                        new ItemStack(Items.diamond, 5),
                        new ItemStack(Items.apple, 12)));
                break;
            case "slots":
                tooltip.property(tr("slots"), "3 / 27");
                break;
            case "growth":
                tooltip.bar("sample.growth", 0.57f, 0xC9A227, tr("growth") + ": 57%");
                break;
            case "redstone":
                tooltip.property(tr("power"), "15", 0xFF5F5F);
                break;
            case "spawner":
                tooltip.property(tr("spawns"), I18n.format("entity.Zombie.name"));
                break;
            case "brewing":
                tooltip.bar("sample.brewing", 0.4f, 0xB65CFF, seconds("12"));
                break;
            case "music":
                tooltip.property(tr("note"), "F# (12)", 0xFFC857);
                break;
            case "registry":
                tooltip.text("\u00a78minecraft:stone:0");
                break;
            case "health":
                tooltip.bar("sample.health", 0.7f, 0x9BC63D, "14 / 20");
                break;
            case "armor":
                tooltip.property(tr("armor"), "8");
                break;
            case "equipment":
                tooltip.items(Arrays.asList(new ItemStack(Items.iron_sword), new ItemStack(Items.golden_helmet)));
                break;
            case "effects":
                tooltip.property(I18n.format("potion.moveSpeed") + " II", "1:24", 0x7CAFC6);
                break;
            case "profession":
                tooltip.property(tr("profession"), tr("profession.1"), 0xFFC857);
                break;
            case "horse":
                tooltip.property(tr("speed"), "11.3 " + tr("blocksPerSecond"));
                tooltip.property(tr("jump"), "3.2 " + tr("blocks"));
                break;
            case "owner":
                tooltip.property(tr("owner"), "Steve");
                break;
            case "baby":
                tooltip.text(tr("baby"));
                break;
            case "frame":
                tooltip.property(tr("item"), new ItemStack(Items.diamond).getDisplayName());
                break;
            case "temperature":
                tooltip.property(tr("temperature"), FluidBlockProvider.temperature(300));
                break;
            case "density":
                tooltip.property(tr("density"), "1000");
                break;
            case "viscosity":
                tooltip.property(tr("viscosity"), "1000");
                break;
            case "light":
                tooltip.property(tr("light"), "15");
                break;
            default:
        }
    }

    private static String tr(String key) {
        return I18n.format("wailareborn." + key);
    }

    private static String seconds(String value) {
        return I18n.format("wailareborn.seconds", value);
    }
}
