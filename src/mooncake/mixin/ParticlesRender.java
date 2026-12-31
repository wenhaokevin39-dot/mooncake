package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.particle.ParticleEngine.class, remap=false)
abstract class ParticlesRender {
    @Inject(method="render", at=@At("HEAD"))
    private void mooncake$particle_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.PARTICLE_RENDER);
    }
    @Inject(method="render", at=@At("RETURN"))
    private void mooncake$particle_render_end(CallbackInfo ci) {
        Probes.end(Probes.PARTICLE_RENDER);
    }
}
