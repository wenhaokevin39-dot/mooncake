package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.particle.ParticleEngine.class, remap=false)
abstract class Particles {
    @Inject(method="m_107388_", at=@At("HEAD"))
    private void mooncake$tick_particles_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_PARTICLES);
    }
    @Inject(method="m_107388_", at=@At("RETURN"))
    private void mooncake$tick_particles_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_PARTICLES);
    }
}
