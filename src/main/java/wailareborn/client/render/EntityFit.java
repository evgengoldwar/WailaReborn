package wailareborn.client.render;

import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.item.ItemStack;

import wailareborn.Errors;
import wailareborn.client.Animation;

/**
 * Real size of the model of a mob, measured in a small invisible picture of it. Hitboxes say little about it: heads,
 * wings, tentacles and swords are often outside.
 */
final class EntityFit {

    private static final int SIZE = 128;
    private static final Offscreen PICTURE = new Offscreen(SIZE);
    /** Smaller things stay small instead of filling the whole square, in blocks. */
    private static final float SMALLEST = 0.4f;
    /** Part of the square that stays free on all sides together. */
    private static final float MARGIN = 0.08f;
    private static final int MAX_ENTRIES = 100;
    /** Time between two measurements in milliseconds. Gets longer, since less and less is new. */
    private static final int FIRST_INTERVAL = 250, LAST_INTERVAL = 4000;

    private static final Map<String, EntityFit> CACHE = new LinkedHashMap<String, EntityFit>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, EntityFit> eldest) {
            return size() > MAX_ENTRIES;
        }
    };
    private static boolean broken;

    /** Edges in blocks, relative to the middle of the hitbox and as seen by the viewer. Only ever grow. */
    private float left = Float.POSITIVE_INFINITY, right = Float.NEGATIVE_INFINITY, bottom = left, top = right;
    /** What is used for drawing. Follows the edges smoothly. The extent is 0 until something was measured. */
    private float middleX, middleY, extent;
    private long next;
    private int count;

    private EntityFit() {}

    /** @return null if the model cannot be measured, then only the hitbox is known */
    static EntityFit of(Entity entity, float partial) {
        if (broken || !Offscreen.isSupported()) return null;
        String key = key(entity);
        EntityFit fit = CACHE.get(key);
        long now = System.currentTimeMillis();
        // Falling over is no size to remember.
        boolean dying = entity instanceof EntityLivingBase && ((EntityLivingBase) entity).deathTime > 0;
        if (dying || fit != null && now < fit.next) return fit == null || fit.extent == 0 ? null : fit;
        if (fit == null) {
            fit = new EntityFit();
            CACHE.put(key, fit);
        }
        fit.next = now + Math.min(LAST_INTERVAL, FIRST_INTERVAL * ++fit.count);
        try {
            if (fit.measure(entity, partial) && fit.extent == 0) fit.follow(1);
        } catch (Exception | LinkageError e) {
            broken = true;
            Errors.report("size of " + entity.getClass(), e);
            return null;
        }
        return fit.extent == 0 ? null : fit;
    }

    /** Everything that changes the outline for longer than a moment. */
    private static String key(Entity entity) {
        StringBuilder key = new StringBuilder(
            entity.getClass()
                .getName());
        key.append(Math.round(entity.width * 10))
            .append('/')
            .append(Math.round(entity.height * 10));
        if (entity instanceof EntityHorse) key.append('/')
            .append(((EntityHorse) entity).getHorseType());
        if (entity instanceof EntityLivingBase) {
            if (((EntityLivingBase) entity).isChild()) key.append("/child");
            for (int slot = 0; slot < 5; slot++) {
                ItemStack stack = ((EntityLivingBase) entity).getEquipmentInSlot(slot);
                key.append(stack == null ? "-" : "+");
            }
        }
        return key.toString();
    }

    private boolean measure(Entity entity, float partial) {
        float guess = Math.max(1, Math.max(entity.width, entity.height));
        if (entity instanceof EntityDragon) guess = 9;
        // Three times as big as the hitbox to start with. Bigger models are drawn again at a smaller scale.
        float scale = SIZE / 3f / guess;
        float middle = SIZE / 2f;
        for (int attempt = 0; attempt < 4; attempt++, scale /= 2.5f) {
            float s = scale;
            ByteBuffer pixels = PICTURE.draw(() -> {
                // Everything between the two ends of the movement.
                for (int sway = -1; sway <= 1; sway++) {
                    ModelRenderer.draw(entity, middle, middle, s, sway, partial);
                }
            });
            int minX = SIZE, maxX = -1, minY = SIZE, maxY = -1;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if ((pixels.get((y * SIZE + x) * 4 + 3) & 255) < 10) continue;
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
            // Invisible, or nothing but light.
            if (maxX < 0) return false;
            boolean cut = minX == 0 || minY == 0 || maxX == SIZE - 1 || maxY == SIZE - 1;
            if (cut && attempt < 3) continue;
            left = Math.min(left, (minX - middle) / scale);
            right = Math.max(right, (maxX + 1 - middle) / scale);
            // The first line of the picture is the lowest.
            bottom = Math.min(bottom, (minY - middle) / scale);
            top = Math.max(top, (maxY + 1 - middle) / scale);
            return true;
        }
        return false;
    }

    /** @param part how much of the way to the measured size is covered at once, 0..1 */
    private void follow(float part) {
        middleX += ((left + right) / 2 - middleX) * part;
        middleY += ((bottom + top) / 2 - middleY) * part;
        extent += (Math.max(SMALLEST, Math.max(right - left, top - bottom)) - extent) * part;
    }

    /** Call once per drawing. */
    void follow() {
        follow(Math.min(1, Animation.delta() * 8));
    }

    /** Pixels per block at which the model fits into a square. */
    float scale(float size) {
        return size * (1 - MARGIN) / extent;
    }

    float middleX() {
        return middleX;
    }

    float middleY() {
        return middleY;
    }
}
