package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=com.mojang.blaze3d.vertex.BufferBuilder.class, remap=false)
abstract class Buffers {
    @Inject(method="m_231177_", at=@At("HEAD"))
    private void mooncake$buffer_build_begin(CallbackInfoReturnable<?> ci) {
        Probes.begin(Probes.BUFFER_BUILD);
    }
    @Inject(method="m_231177_", at=@At("RETURN"))
    private void mooncake$buffer_build_end(CallbackInfoReturnable<?> ci) {
        Probes.end(Probes.BUFFER_BUILD);
        Probes.buffer(ci.getReturnValue(),true);
    }
}
