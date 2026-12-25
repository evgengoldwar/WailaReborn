package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.seconds;
import static wailareborn.client.provider.VanillaBlockProvider.tr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import wailareborn.Errors;
import wailareborn.api.IEntityProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.IconElement;
import wailareborn.client.element.LineElement;

/** When animals grow up, whether they can breed and what they eat. */
public class AnimalProvider implements IEntityProvider {

    private static final float GROWING_TICKS = 24000, RESTING_TICKS = 6000;
    /** Wolves alone like any kind of meat. */
    private static final int MAX_FOOD = 6;
    private static final int READY = 0x5BE06B, LOVE = 0xFF7DB0;

    private static final Map<Class<?>, List<ItemStack>> FOOD = new HashMap<>();

    @Override
    public void append(Entity entity, NBTTagCompound data, Tooltip tooltip) {
        if (!(entity instanceof EntityAgeable)) return;
        int age = ((EntityAgeable) entity).getGrowingAge();
        if (((EntityAgeable) entity).isChild()) {
            if (age < 0) child(-age, tooltip);
            else tooltip.row("baby")
                .text(tr("baby"));
            return;
        }
        if (!(entity instanceof EntityAnimal)) return;
        EntityAnimal animal = (EntityAnimal) entity;
        if (data.hasKey("egg")) egg(data.getInteger("egg"), tooltip);

        boolean horse = animal instanceof EntityHorse;
        boolean wild = horse ? !((EntityHorse) animal).isTame()
            : animal instanceof EntityTameable && !((EntityTameable) animal).isTamed();
        if (wild) {
            // Horses are tamed by riding them.
            if (animal instanceof EntityWolf)
                food("tame", Collections.singletonList(new ItemStack(Items.bone)), tooltip);
            else if (animal instanceof EntityOcelot) food("tame", food(animal), tooltip);
            return;
        }
        // Mules, zombies and skeletons.
        if (horse && ((EntityHorse) animal).func_110222_cv()) return;
        List<ItemStack> food = horse
            ? Arrays.asList(new ItemStack(Items.golden_carrot), new ItemStack(Items.golden_apple))
            : food(animal);
        // Without food there is no way to breed it.
        if (food.isEmpty()) return;
        breeding(age, data.getBoolean("love"), tooltip);
        food("food", food, tooltip);
    }

    /** @param ticks until it is grown up */
    public static void child(int ticks, Tooltip tooltip) {
        String label = tr("baby") + ": " + tr("adultIn") + " " + seconds(ticks);
        tooltip.row("baby")
            .add(new BarElement("animal.age", 1 - ticks / GROWING_TICKS, 0x6FC3E8, label).withoutTrail());
    }

    /** @param ticks until it can breed again, 0 if it can now */
    public static void breeding(int ticks, boolean inLove, Tooltip tooltip) {
        tooltip.row("breeding");
        if (inLove) {
            tooltip.property(tr("breeding"), tr("breeding.love"), LOVE);
        } else if (ticks > 0) {
            String label = tr("breeding.in") + " " + seconds(ticks);
            tooltip.add(new BarElement("animal.breeding", 1 - ticks / RESTING_TICKS, LOVE, label).withoutTrail());
        } else {
            tooltip.property(tr("breeding"), tr("breeding.ready"), READY);
        }
    }

    public static void egg(int ticks, Tooltip tooltip) {
        tooltip.row("egg")
            .property(tr("egg"), seconds(ticks));
    }

    public static void food(String label, List<ItemStack> food, Tooltip tooltip) {
        if (food.isEmpty()) return;
        LineElement line = new LineElement().text(tr(label) + ": ");
        for (int i = 0; i < Math.min(MAX_FOOD, food.size()); i++) line.part(new IconElement(food.get(i), null));
        if (food.size() > MAX_FOOD) line.text("+" + (food.size() - MAX_FOOD));
        tooltip.row("food")
            .add(line);
    }

    /** Asks the animal about every item once, so that animals of other mods work as well. */
    private static List<ItemStack> food(EntityAnimal animal) {
        List<ItemStack> known = FOOD.get(animal.getClass());
        if (known != null) return known;
        List<ItemStack> food = new ArrayList<>();
        // Remembered before asking, so that an error does not come again every tick.
        FOOD.put(animal.getClass(), food);
        for (Object item : Item.itemRegistry) {
            ItemStack stack = new ItemStack((Item) item);
            try {
                if (animal.isBreedingItem(stack)) food.add(stack);
            } catch (Exception | LinkageError e) {
                Errors.report("food of " + animal.getClass(), e);
                break;
            }
        }
        return food;
    }
}
