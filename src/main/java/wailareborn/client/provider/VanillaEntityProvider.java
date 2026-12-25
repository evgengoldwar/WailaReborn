package wailareborn.client.provider;

import static wailareborn.client.provider.VanillaBlockProvider.seconds;
import static wailareborn.client.provider.VanillaBlockProvider.tr;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.common.util.Constants;

import wailareborn.api.IEntityProvider;
import wailareborn.api.Tooltip;
import wailareborn.client.render.Draw;

public class VanillaEntityProvider implements IEntityProvider {

    @Override
    public void append(Entity entity, NBTTagCompound data, Tooltip tooltip) {
        if (entity instanceof EntityItemFrame) {
            ItemStack item = ((EntityItemFrame) entity).getDisplayedItem();
            if (item != null) tooltip.row("frame")
                .property(tr("item"), item.getDisplayName());
        }
        if (!(entity instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) entity;

        float health = Math.max(0, living.getHealth()), max = living.getMaxHealth();
        float part = max <= 0 ? 0 : Math.min(1, health / max);
        int color = part > 0.5f ? Draw.mix(0xF2C230, 0x4CC94A, part * 2 - 1) : Draw.mix(0xE5383B, 0xF2C230, part * 2);
        tooltip.row("health")
            .bar("health", part, color, number(health) + " / " + number(max));

        int armor = living.getTotalArmorValue();
        if (armor > 0) tooltip.row("armor")
            .property(tr("armor"), Integer.toString(armor));

        if (entity instanceof EntityVillager) {
            int profession = ((EntityVillager) entity).getProfession();
            tooltip.row("profession");
            tooltip.property(
                tr("profession"),
                profession >= 0 && profession < 5 ? tr("profession." + profession) : "#" + profession,
                0xFFC857);
        }
        if (entity instanceof EntityHorse) {
            EntityHorse horse = (EntityHorse) entity;
            double speed = horse.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue() * 43.17;
            double jump = horse.getHorseJumpStrength();
            // Fit of the height reached for a given jump strength.
            double blocks = -0.1817584952 * jump * jump * jump + 3.689713992 * jump * jump
                + 2.128599134 * jump
                - 0.343930367;
            tooltip.row("horse");
            tooltip.property(tr("speed"), String.format("%.1f", speed) + " " + tr("blocksPerSecond"));
            tooltip.property(tr("jump"), String.format("%.1f", blocks) + " " + tr("blocks"));
        }
        if (entity instanceof EntityTameable && ((EntityTameable) entity).isTamed()
            || entity instanceof EntityHorse && ((EntityHorse) entity).isTame()) {
            tooltip.row("owner");
            EntityLivingBase owner = entity instanceof EntityTameable ? ((EntityTameable) entity).getOwner() : null;
            if (owner != null) tooltip.property(tr("owner"), owner.getCommandSenderName());
            else tooltip.text(tr("tamed"));
        }
        if (entity instanceof EntityAgeable && living.isChild()) tooltip.row("baby")
            .text(tr("baby"));

        List<ItemStack> equipment = new ArrayList<>();
        for (int slot = 0; slot < 5; slot++) {
            ItemStack stack = living.getEquipmentInSlot(slot == 0 ? 0 : 5 - slot);
            if (stack != null && stack.getItem() != null) equipment.add(stack);
        }
        tooltip.row("equipment")
            .items(equipment);
        tooltip.row("effects");

        NBTTagList effects = data.getTagList("effects", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < effects.tagCount(); i++) {
            PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(effects.getCompoundTagAt(i));
            if (effect == null) continue;
            String name = I18n.format(effect.getEffectName());
            if (effect.getAmplifier() > 0) name += " " + I18n.format("potion.potency." + effect.getAmplifier());
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            tooltip.property(name, seconds(effect.getDuration()), Draw.brighten(potion.getLiquidColor()));
        }
    }

    private static String number(float value) {
        return value == (int) value ? Integer.toString((int) value) : String.format("%.1f", value);
    }
}
