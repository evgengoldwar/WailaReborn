package wailareborn.mixins;

import javax.annotation.Nonnull;

import com.gtnewhorizon.gtnhmixins.builders.IMixins;
import com.gtnewhorizon.gtnhmixins.builders.MixinBuilder;

public enum Mixins implements IMixins {

    ACCESSORS(new MixinBuilder().setPhase(Phase.EARLY)
        .addClientMixins("AccessorPlayerControllerMP")),
    HIDE_WAILA(new MixinBuilder().setPhase(Phase.LATE)
        .addRequiredMod(TargetMods.WAILA)
        .addClientMixins("MixinWailaOverlay"));

    private final MixinBuilder builder;

    Mixins(MixinBuilder builder) {
        this.builder = builder;
    }

    @Nonnull
    @Override
    public MixinBuilder getBuilder() {
        return builder;
    }
}
