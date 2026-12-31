package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer.class, remap=false)
abstract class Release {
    @Inject(method="m_231200_", at=@At("HEAD"))
    private void mooncake$buffer_release_begin(CallbackInfo ci) {
        Probes.begin(Probes.BUFFER_RELEASE);
    }
    @Inject(method="m_231200_", at=@At("RETURN"))
    private void mooncake$buffer_release_end(CallbackInfo ci) {
        Probes.end(Probes.BUFFER_RELEASE);
        Probes.buffer(this,false);
    }
}
