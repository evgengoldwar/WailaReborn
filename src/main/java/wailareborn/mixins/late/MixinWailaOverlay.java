package wailareborn.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mcp.mobius.waila.overlay.OverlayRenderer;
import wailareborn.Config;

/** Keeps the original Waila, which other mods depend on, from drawing its tooltip over ours. */
@Mixin(value = OverlayRenderer.class, remap = false)
public class MixinWailaOverlay {

    @Inject(method = "renderOverlay*", at = @At("HEAD"), cancellable = true, require = 0)
    private static void wailareborn$hide(CallbackInfo ci) {
        if (Config.enabled && Config.hideWaila) ci.cancel();
    }
}
