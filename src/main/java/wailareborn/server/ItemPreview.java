package wailareborn.server;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

/** Network copy for an icon. Do not send books, inventories, cell contents or a whole nested tile entity. */
public final class ItemPreview {

    private static final String[] VALUES = { "Damage", "Color", "color", "Charge", "charge", "Energy", "energy",
        "GT.ItemCharge", "Potion", "CustomPotionColor", "SkullOwner", "Unbreakable" };

    private ItemPreview() {}

    public static NBTTagCompound of(ItemStack stack) {
        NBTTagCompound item = stack.writeToNBT(new NBTTagCompound());
        NBTTagCompound source = stack.getTagCompound();
        if (source == null) return item;
        // writeToNBT can share the original tag. Replace it, never remove keys from the stack itself.
        item.removeTag("tag");
        NBTTagCompound visual = visualTag(source);
        if (!visual.hasNoTags()) item.setTag("tag", visual);
        return item;
    }

    static NBTTagCompound visualTag(NBTTagCompound source) {
        NBTTagCompound visual = new NBTTagCompound();
        values(source, visual, VALUES);
        fields(source, visual, "display", "Name", "color");
        fields(source, visual, "SkullOwner", "Name", "Id");
        fields(source, visual, "Fluid", "FluidName", "Amount");
        fields(
            source,
            visual,
            "GT.ToolStats",
            "PrimaryMaterial",
            "SecondaryMaterial",
            "Damage",
            "MaxDamage",
            "Mode",
            "Electric",
            "MaxCharge",
            "Voltage",
            "Tier",
            "SpecialData");
        fields(source, visual, "InfiTool", "Head", "Handle", "Accessory", "Extra", "Damage", "TotalDurability");
        list(source, visual, "ench", "id", "lvl");
        list(source, visual, "StoredEnchantments", "id", "lvl");
        list(source, visual, "CustomPotionEffects", "Id", "Amplifier", "Duration", "Ambient");
        return visual;
    }

    private static void values(NBTTagCompound from, NBTTagCompound to, String... keys) {
        for (String key : keys) {
            NBTBase value = from.getTag(key);
            if (value == null) continue;
            if (from.hasKey(key, Constants.NBT.TAG_ANY_NUMERIC)
                || value.getId() == Constants.NBT.TAG_STRING && from.getString(key)
                    .length() <= 256) {
                to.setTag(key, value.copy());
            }
        }
    }

    private static void fields(NBTTagCompound from, NBTTagCompound to, String name, String... keys) {
        if (!from.hasKey(name, Constants.NBT.TAG_COMPOUND)) return;
        NBTTagCompound fields = new NBTTagCompound();
        values(from.getCompoundTag(name), fields, keys);
        if (!fields.hasNoTags()) to.setTag(name, fields);
    }

    private static void list(NBTTagCompound from, NBTTagCompound to, String name, String... keys) {
        if (!from.hasKey(name, Constants.NBT.TAG_LIST)) return;
        NBTTagList entries = from.getTagList(name, Constants.NBT.TAG_COMPOUND);
        NBTTagList result = new NBTTagList();
        for (int i = 0; i < Math.min(entries.tagCount(), 16); i++) {
            NBTTagCompound fields = new NBTTagCompound();
            values(entries.getCompoundTagAt(i), fields, keys);
            if (!fields.hasNoTags()) result.appendTag(fields);
        }
        if (result.tagCount() > 0) to.setTag(name, result);
    }
}
