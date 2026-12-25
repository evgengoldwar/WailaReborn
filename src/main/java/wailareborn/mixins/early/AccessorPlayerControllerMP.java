package wailareborn.mixins.early;

import net.minecraft.client.multiplayer.PlayerControllerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerControllerMP.class)
public interface AccessorPlayerControllerMP {

    /** Progress of the block currently being mined, 0..1. */
    @Accessor("curBlockDamageMP")
    float wailareborn$getBlockDamage();
}
