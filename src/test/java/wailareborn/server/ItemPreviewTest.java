package wailareborn.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import org.junit.Test;

public class ItemPreviewTest {

    @Test
    public void preservesVisibleToolDetailsWithoutSendingContents() {
        NBTTagCompound source = new NBTTagCompound();
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "Drill");
        display.setInteger("color", 0xabcdef);
        display.setString("Lore", "private");
        source.setTag("display", display);
        NBTTagCompound tool = new NBTTagCompound();
        tool.setString("PrimaryMaterial", "Steel");
        tool.setLong("MaxDamage", 12345678901L);
        tool.setBoolean("Electric", true);
        tool.setTag("Items", new NBTTagList());
        source.setTag("GT.ToolStats", tool);
        source.setTag("BlockEntityTag", new NBTTagCompound());
        source.setTag("Items", new NBTTagList());
        source.setString("pages", "private");

        NBTTagCompound preview = ItemPreview.visualTag(source);
        NBTTagCompound icon = preview.getCompoundTag("display");
        assertEquals("Drill", icon.getString("Name"));
        assertEquals(0xabcdef, icon.getInteger("color"));
        assertFalse(icon.hasKey("Lore"));
        NBTTagCompound visible = preview.getCompoundTag("GT.ToolStats");
        assertEquals("Steel", visible.getString("PrimaryMaterial"));
        assertEquals(12345678901L, visible.getLong("MaxDamage"));
        assertTrue(visible.getBoolean("Electric"));
        assertFalse(visible.hasKey("Items"));
        assertFalse(preview.hasKey("BlockEntityTag"));
        assertFalse(preview.hasKey("Items"));
        assertFalse(preview.hasKey("pages"));
        icon.setString("Name", "renamed");
        assertEquals("Drill", display.getString("Name"));
        assertTrue(source.hasKey("Items"));
        assertTrue(tool.hasKey("Items"));
    }

    @Test
    public void capsListsAndRejectsNestedPayloadsInDisplayFields() {
        NBTTagCompound source = new NBTTagCompound();
        NBTTagList enchantments = new NBTTagList();
        for (int i = 0; i < 32; i++) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("id", i);
            entry.setInteger("lvl", 2);
            entry.setTag("Items", new NBTTagList());
            enchantments.appendTag(entry);
        }
        source.setTag("ench", enchantments);
        source.setTag("Charge", new NBTTagCompound());
        source.setString("SkullOwner", new String(new char[257]));

        NBTTagCompound preview = ItemPreview.visualTag(source);
        NBTTagList visible = preview.getTagList("ench", Constants.NBT.TAG_COMPOUND);
        assertEquals(16, visible.tagCount());
        assertEquals(
            15,
            visible.getCompoundTagAt(15)
                .getInteger("id"));
        assertEquals(
            2,
            visible.getCompoundTagAt(15)
                .getInteger("lvl"));
        assertFalse(
            visible.getCompoundTagAt(15)
                .hasKey("Items"));
        assertFalse(preview.hasKey("Charge"));
        assertFalse(preview.hasKey("SkullOwner"));
        assertEquals(32, enchantments.tagCount());
    }
}
