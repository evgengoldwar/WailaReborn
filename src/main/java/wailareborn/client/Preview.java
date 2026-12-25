package wailareborn.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import wailareborn.Config;
import wailareborn.client.element.FurnaceElement;

/** The real tooltip with an example instead of what the player looks at. Used by the settings. */
public final class Preview {

    public enum Example {
        BLOCK,
        MOB,
        FLUID
    }

    private static final Map<String, Block> BLOCKS = new HashMap<>();

    private final Overlay overlay = new Overlay(true);
    private Example example = Example.BLOCK;
    private Target target;
    private EntityZombie zombie;
    /** Rows to show instead of an example. */
    private List<Rows.Row> rows;
    private String rowsTitle;
    private Block rowsBlock;
    private boolean lastSeen;

    public Example getExample() {
        return example;
    }

    /** Mobs need a world, so there are none in the settings opened from the main menu. */
    public boolean isAvailable(Example example) {
        return example != Example.MOB || Minecraft.getMinecraft().theWorld != null;
    }

    public void setExample(Example example) {
        if (isAvailable(example)) this.example = example;
        update();
    }

    /** Shows what the player looked at before the settings were opened. */
    public void showLastSeen() {
        lastSeen = true;
        rows = null;
        update();
    }

    public static boolean hasLastSeen() {
        return ClientHandler.lastSeen != null;
    }

    /** Ids of the rows that the last seen block or mob has, also of the hidden ones. */
    public static Set<String> lastSeenRows() {
        return hasLastSeen() ? ClientHandler.lastSeen.tooltip.getRows() : Collections.<String>emptySet();
    }

    /** Shows an example of each row, on a block of the mod. */
    public void showRows(String mod, List<Rows.Row> rows) {
        lastSeen = false;
        this.rows = rows;
        rowsTitle = Rows.modName(mod);
        rowsBlock = BLOCKS.computeIfAbsent(mod, Preview::findBlock);
        update();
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
        return Config.enabled && (example != Example.MOB || Config.showEntities)
            && (example != Example.FLUID || Config.showFluids);
    }

    /** Applies changed settings. Call every tick. */
    public void update() {
        target = create();
        overlay.setTarget(isShown() ? target : null);
    }

    private Target create() {
        if (lastSeen) return ClientHandler.lastSeen;
        if (rows != null) {
            Target target = Target.example(rowsBlock, rowsTitle);
            for (Rows.Row row : rows) Samples.add(row, target.tooltip);
            return target;
        }
        switch (example) {
            case MOB:
                if (zombie == null) {
                    zombie = new EntityZombie(Minecraft.getMinecraft().theWorld);
                    zombie.setHealth(14);
                    zombie.setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
                    zombie.setCurrentItemOrArmor(4, new ItemStack(Items.golden_helmet));
                }
                return Target.example(zombie);
            case FLUID:
                return Target.example(Blocks.water, 0, null);
            default:
                Target furnace = Target.example(Blocks.lit_furnace, 3, new ItemStack(Blocks.furnace));
                ItemStack[] slots = { new ItemStack(Blocks.iron_ore, 12), new ItemStack(Items.coal, 7),
                    new ItemStack(Items.iron_ingot, 3) };
                furnace.tooltip.row("furnace")
                    .add(new FurnaceElement(slots, Minecraft.getSystemTime() % 10000L / 10000f));
                return furnace;
        }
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
