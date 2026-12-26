package wailareborn.client;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.registry.GameRegistry;
import wailareborn.api.Tooltip;
import wailareborn.client.element.CellsElement;
import wailareborn.client.element.FluidElement;
import wailareborn.client.element.FurnaceElement;
import wailareborn.client.element.MachineElement;
import wailareborn.client.element.ToolsElement;
import wailareborn.client.provider.AnimalProvider;
import wailareborn.client.provider.FluidBlockProvider;
import wailareborn.client.provider.ManaProvider;
import wailareborn.client.provider.NetworkProvider;
import wailareborn.client.provider.PlantProvider;
import wailareborn.client.provider.ThaumcraftProvider;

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
                tooltip.bar("sample.energy", 0.6f, 0xE8B923, Numbers.of("energy", 314572, 524288) + " EU");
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
                PlantProvider.stage(4, 7, tooltip);
                break;
            case "growthTime":
                PlantProvider.time(28000, tooltip);
                break;
            case "growthProblem":
                PlantProvider.problem("dry", 0xFFB347, tooltip);
                break;
            case "node":
                ThaumcraftProvider.node("PURE", "BRIGHT", tooltip);
                break;
            case "vis":
                ThaumcraftProvider.aspect("Aer", 0xFFFF7E, 27, 40, tooltip);
                break;
            case "aspects":
                ThaumcraftProvider.aspect("Aqua", 0x3CD4FC, 32, 0, tooltip);
                break;
            case "mana":
                ManaProvider.mana(750000, 1000000, tooltip);
                break;
            case "manaState":
                ManaProvider.manaMode(true, tooltip);
                break;
            case "altarTier":
                ManaProvider.altarTier(3, tooltip);
                break;
            case "lifeEssence":
                ManaProvider.lifeEssence(6400, 10000, tooltip);
                break;
            case "altarProgress":
                ManaProvider.altarProgress(1300, 2000, tooltip);
                break;
            case "aeNetwork":
                NetworkProvider.devices(42, 3, tooltip);
                break;
            case "channels":
                NetworkProvider.channels(5, 8, tooltip);
                break;
            case "aeEnergy":
                tooltip.bar(
                    "sample.network",
                    0.75f,
                    0x9B6BFF,
                    tr("network") + ": " + Numbers.of("network", 1200000, 1600000) + " AE");
                break;
            case "aeUsage":
                NetworkProvider.usage(86.4, 120, tooltip);
                break;
            case "cells":
                NetworkProvider.bytes(48200, 81920, tooltip);
                break;
            case "cellTypes":
                NetworkProvider.types(74, 189, tooltip);
                break;
            case "cellSlots":
                tooltip.add(
                    new CellsElement(
                        Arrays.asList(
                            new CellsElement.Cell(cell("ItemBasicStorageCell.1k"), 0.95f, 0.6f),
                            new CellsElement.Cell(cell("ItemBasicStorageCell.16k"), 0.7f, 0.3f),
                            new CellsElement.Cell(cell("ItemBasicStorageCell.64k"), 0.35f, 0.15f))));
                break;
            case "crafting":
                tooltip.add(NetworkProvider.output(new ItemStack(Items.compass), 64));
                NetworkProvider.progress(0.4f, 60000, tooltip);
                break;
            case "cpu":
                NetworkProvider.info(65536, 0, 4, tooltip);
                break;
            case "jobs":
                NetworkProvider.jobs(1, 3, tooltip);
                tooltip.add(NetworkProvider.output(new ItemStack(Items.clock), 1500));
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
                AnimalProvider.child(9000, tooltip);
                break;
            case "breeding":
                AnimalProvider.breeding(3600, false, tooltip);
                break;
            case "food":
                AnimalProvider.food("food", Collections.singletonList(new ItemStack(Items.wheat)), tooltip);
                break;
            case "egg":
                AnimalProvider.egg(4200, tooltip);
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

    /** A chest if Applied Energistics is not there or has another name for it. */
    private static ItemStack cell(String name) {
        Item item = GameRegistry.findItem("appliedenergistics2", "item." + name);
        return item == null ? new ItemStack(Blocks.chest) : new ItemStack(item);
    }

    private static String tr(String key) {
        return I18n.format("wailareborn." + key);
    }

    private static String seconds(String value) {
        return I18n.format("wailareborn.seconds", value);
    }
}
