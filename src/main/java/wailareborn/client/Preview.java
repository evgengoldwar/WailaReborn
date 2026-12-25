package wailareborn.client;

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

    private final Overlay overlay = new Overlay(true);
    private Example example = Example.BLOCK;
    private Target target;
    private EntityZombie zombie;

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

    /** Whether the example would be seen in the game with the current settings. */
    public boolean isShown() {
        return Config.enabled && (example != Example.MOB || Config.showEntities)
            && (example != Example.FLUID || Config.showFluids);
    }

    /** Applies changed settings. Call every tick. */
    public void update() {
        target = create();
        overlay.setTarget(isShown() ? target : null);
    }

    private Target create() {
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
                furnace.tooltip.add(new FurnaceElement(slots, Minecraft.getSystemTime() % 10000L / 10000f));
                return furnace;
        }
    }

    public void draw(ScaledResolution resolution, float partial) {
        if (target == null) update();
        overlay.draw(resolution, partial);
        // Keeps the frame of a hidden tooltip in the right place.
        if (!overlay.isVisible()) overlay.layout(target, resolution);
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
