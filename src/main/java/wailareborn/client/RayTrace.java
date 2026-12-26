package wailareborn.client;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import wailareborn.Config;

/** Own ray trace, since the one of the game skips fluids and most entities beyond 3 blocks. */
final class RayTrace {

    private RayTrace() {}

    static MovingObjectPosition trace() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase viewer = mc.renderViewEntity;
        if (viewer == null) return null;
        double reach = mc.playerController.getBlockReachDistance() + Config.extraReach;

        Vec3 look = viewer.getLook(1f);
        boolean fluids = Config.showFluids && !viewer.isInsideOfMaterial(Material.water)
            && !viewer.isInsideOfMaterial(Material.lava);
        // The trace modifies the vectors it is given.
        MovingObjectPosition best = mc.theWorld
            .func_147447_a(viewer.getPosition(1f), end(viewer, look, reach), fluids, false, false);
        if (!Config.showEntities) return best;

        Vec3 eyes = viewer.getPosition(1f);
        Vec3 end = end(viewer, look, reach);
        double bestDistance = best == null ? reach : best.hitVec.distanceTo(eyes);
        AxisAlignedBB area = viewer.boundingBox.addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
            .expand(1, 1, 1);
        List<?> entities = mc.theWorld.getEntitiesWithinAABBExcludingEntity(viewer, area);
        for (Object o : entities) {
            Entity entity = (Entity) o;
            if (!entity.canBeCollidedWith() || entity.isInvisibleToPlayer(mc.thePlayer)
                || entity == viewer.ridingEntity) continue;
            float border = entity.getCollisionBorderSize();
            AxisAlignedBB box = entity.boundingBox.expand(border, border, border);
            double distance;
            if (box.isVecInside(eyes)) {
                distance = 0;
            } else {
                MovingObjectPosition hit = box.calculateIntercept(eyes, end);
                if (hit == null) continue;
                distance = hit.hitVec.distanceTo(eyes);
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new MovingObjectPosition(entity);
            }
        }
        return best;
    }

    private static Vec3 end(EntityLivingBase viewer, Vec3 look, double reach) {
        return viewer.getPosition(1f)
            .addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
    }
}
