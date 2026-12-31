package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.world.level.lighting.LevelLightEngine.class, remap=false)
abstract class LightEngine {
    @Inject(method="m_9323_", at=@At("HEAD"))
    private void mooncake$light_engine_begin(CallbackInfoReturnable<?> ci) {
        Probes.begin(Probes.LIGHT_ENGINE);
    }
    @Inject(method="m_9323_", at=@At("RETURN"))
    private void mooncake$light_engine_end(CallbackInfoReturnable<?> ci) {
        Probes.end(Probes.LIGHT_ENGINE);
    }
}
