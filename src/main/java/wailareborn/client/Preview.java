package wailareborn.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;
import wailareborn.Config;
import wailareborn.Errors;
import wailareborn.client.element.FurnaceElement;
import wailareborn.compat.GregTechTools;

/** The real tooltip with an example instead of what the player looks at. Used by the settings. */
public final class Preview {

    public enum Example {
        BLOCK,
        MOB,
        FLUID,
        PLANT,
        ANIMAL,
        /** ME network of Applied Energistics. */
        NETWORK
    }

    private static final Map<String, Block> BLOCKS = new HashMap<>();

    private final Overlay overlay = new Overlay(true);
    private Example example = Example.BLOCK;
    private Target target;
    private EntityZombie zombie;
    private EntityCow cow;
    /** Rows to show instead of an example. */
    private List<Rows.Row> rows;
    private String rowsGroup, rowsTitle;
    private Block rowsBlock;
    private ItemStack machine;
    private boolean lastSeen;
    private Rows.Kind kind = Rows.Kind.BLOCK;

    public Example getExample() {
        return example;
    }

    /** Mobs need a world, so there are none in the settings opened from the main menu. */
    public boolean isAvailable(Example example) {
        switch (example) {
            case MOB:
            case ANIMAL:
                return Minecraft.getMinecraft().theWorld != null;
            case NETWORK:
                return controller() != null;
            default:
                return true;
        }
    }

    public void setExample(Example example) {
        if (isAvailable(example)) this.example = example;
        update();
    }

    /** Shows what the player looked at before the settings were opened. */
    public void showLastSeen(Rows.Kind kind) {
        this.kind = kind;
        lastSeen = true;
        rows = null;
        update();
    }

    public static boolean hasLastSeen(Rows.Kind kind) {
        return ClientHandler.LAST_SEEN.containsKey(kind);
    }

    /** What the player looked at right before the settings were opened. */
    public static Rows.Kind lastKind() {
        return ClientHandler.lastKind;
    }

    /** Lets the tooltip appear again. */
    public void replay() {
        overlay.replay();
    }

    /** Ids of the rows that the last seen block or mob has, also of the hidden ones. */
    public static Set<String> lastSeenRows(Rows.Kind kind) {
        return hasLastSeen(kind) ? ClientHandler.LAST_SEEN.get(kind).tooltip.getRows() : Collections.<String>emptySet();
    }

    /** @return null without Applied Energistics */
    private static Block controller() {
        return Block.getBlockFromName("appliedenergistics2:tile.BlockController");
    }

    /**
     * Shows an example of each row, on something that fits to them.
     *
     * @param mod id of a mod or a section of our own rows
     */
    public void showRows(Rows.Kind kind, String mod, List<Rows.Row> rows) {
        lastSeen = false;
        this.kind = kind;
        this.rows = rows;
        rowsGroup = mod;
        rowsTitle = Rows.modName(mod);
        machine = null;
        if (kind == Rows.Kind.BLOCK && (Rows.MACHINES.equals(mod) || "gregtech".equals(mod))) {
            selectMachine();
        } else {
            rowsBlock = kind == Rows.Kind.FLUID ? Blocks.water : BLOCKS.computeIfAbsent(mod, Preview::findBlock);
        }
        update();
    }

    /** A machine needs a tile in the world. In the editor use its inventory model, or a vanilla furnace. */
    private void selectMachine() {
        rowsBlock = Blocks.furnace;
        if (!Loader.isModLoaded("gregtech")) return;
        try {
            ItemStack stack = GregTechTools.exampleMachine();
            if (stack == null || stack.getItem() == null) return;
            Block block = Block.getBlockFromItem(stack.getItem());
            if (block == null || block == Blocks.air) return;
            rowsBlock = block;
            machine = stack;
        } catch (Exception | LinkageError e) {
            Errors.report("GregTech machine preview", e);
        }
    }

    private static Block findBlock(String mod) {
        String prefix = mod + ":";
        for (Object o : Block.blockRegistry) {
            Block block = (Block) o;
            String name = Block.blockRegistry.getNameForObject(block);
            // Others may need a place in the world to be drawn.
            if (name != null && name.startsWith(prefix)
                && block.getRenderType() == 0
                && block.renderAsNormalBlock()
                && !block.hasTileEntity(0)) return block;
        }
        return Blocks.stonebrick;
    }

    /** Puts the tooltip somewhere else than in the game. */
    public void fixAt(float middleX, float middleY) {
        overlay.fixAt(middleX, middleY);
    }

    /** Whether the example would be seen in the game with the current settings. */
    public boolean isShown() {
        if (lastSeen || rows != null) return true;
        return Config.enabled && (example != Example.MOB && example != Example.ANIMAL || Config.showEntities)
            && (example != Example.FLUID || Config.showFluids);
    }

    /** Applies changed settings. Call every tick. */
    public void update() {
        target = create();
        overlay.setTarget(isShown() ? target : null);
    }

    private Target create() {
        if (lastSeen) return ClientHandler.LAST_SEEN.get(kind);
        if (rows != null) {
            Target target;
            if (kind == Rows.Kind.MOB && isAvailable(Example.MOB)) {
                target = Target.example(rowsGroup.equals(Rows.ANIMALS) ? cow() : zombie(), rowsTitle);
            } else if (rowsGroup.equals(Rows.PLANTS)) {
                target = Target.example(Blocks.wheat, 4, rowsTitle, kind);
            } else if (rowsGroup.equals(Rows.NETWORK) && controller() != null) {
                target = Target.exampleIcon(controller(), rowsTitle);
            } else if (machine != null) {
                target = Target.exampleIcon(rowsBlock, machine, rowsTitle);
            } else {
                target = Target.example(rowsBlock, rowsBlock == Blocks.furnace ? 3 : 0, rowsTitle, kind);
            }
            for (Rows.Row row : rows) Samples.add(row, target.tooltip);
            return target;
        }
        switch (example) {
            case MOB:
                return Target.example(zombie());
            case PLANT:
                Target wheat = Target.example(Blocks.wheat, 4, new ItemStack(Items.wheat));
                samples(wheat, Rows.PLANTS, "");
                return wheat;
            case ANIMAL:
                Target animal = Target.example(cow(), I18n.format("entity.Cow.name"));
                Samples.add(Rows.get(Rows.Kind.MOB, "health"), animal.tooltip);
                samples(animal, Rows.ANIMALS, "egg");
                return animal;
            case NETWORK:
                Target network = Target.exampleIcon(controller(), null);
                samples(network, Rows.NETWORK, "cpu");
                return network;
            case FLUID:
                Target water = Target.example(Blocks.water, 0, null);
                for (Rows.Row row : Rows.all(Rows.Kind.FLUID)) {
                    if (row.isOurs() && !row.id.equals("registry")) Samples.add(row, water.tooltip);
                }
                return water;
            default:
                Target furnace = Target.example(Blocks.lit_furnace, 3, new ItemStack(Blocks.furnace));
                ItemStack[] slots = { new ItemStack(Blocks.iron_ore, 12), new ItemStack(Items.coal, 7),
                    new ItemStack(Items.iron_ingot, 3) };
                furnace.tooltip.row("furnace")
                    .add(new FurnaceElement(slots, Minecraft.getSystemTime() % 10000L / 10000f));
                return furnace;
        }
    }

    /** @param except one row that does not belong to this example */
    private static void samples(Target target, String group, String except) {
        for (Rows.Row row : Rows.all(target.tooltip.getKind())) {
            if (row.group()
                .equals(group) && !row.id.equals(except)) Samples.add(row, target.tooltip);
        }
    }

    private EntityCow cow() {
        if (cow == null) cow = new EntityCow(Minecraft.getMinecraft().theWorld);
        return cow;
    }

    private EntityZombie zombie() {
        if (zombie == null) {
            zombie = new EntityZombie(Minecraft.getMinecraft().theWorld);
            zombie.setHealth(14);
            zombie.setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
            zombie.setCurrentItemOrArmor(4, new ItemStack(Items.golden_helmet));
        }
        return zombie;
    }

    public void draw(ScaledResolution resolution, float partial) {
        if (target == null) update();
        overlay.draw(resolution, partial);
        // Keeps the frame of a hidden tooltip in the right place.
        if (target != null && !overlay.isVisible()) overlay.layout(target, resolution);
    }

    public float getLeft() {
        return overlay.getLeft();
    }

    public float getTop() {
        return overlay.getTop();
    }

    public float getWidth() {
        return overlay.getWidth();
    }

    public float getHeight() {
        return overlay.getHeight();
    }

    public boolean contains(int x, int y) {
        return x >= getLeft() && y >= getTop() && x < getLeft() + getWidth() && y < getTop() + getHeight();
    }

    public float anchorX(float left) {
        return overlay.anchorX(left);
    }

    public float anchorY(float top) {
        return overlay.anchorY(top);
    }
}
