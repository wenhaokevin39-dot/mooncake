package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.world.level.chunk.ChunkAccess.class, remap=false)
abstract class SkySources {
    @Inject(method="m_284190_", at=@At("HEAD"))
    private void mooncake$sky_sources_begin(CallbackInfo ci) {
        Probes.begin(Probes.SKY_SOURCES);
    }
    @Inject(method="m_284190_", at=@At("RETURN"))
    private void mooncake$sky_sources_end(CallbackInfo ci) {
        Probes.end(Probes.SKY_SOURCES);
    }
}
