package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.ClientPacketListener.class, remap=false)
abstract class Lighting {
    @Inject(method="m_194248_", at=@At("HEAD"))
    private void mooncake$light_apply_begin(CallbackInfo ci) {
        Probes.begin(Probes.LIGHT_APPLY);
    }
    @Inject(method="m_194248_", at=@At("RETURN"))
    private void mooncake$light_apply_end(CallbackInfo ci) {
        Probes.end(Probes.LIGHT_APPLY);
    }
    @Inject(method="m_194212_", at=@At("HEAD"))
    private void mooncake$light_sections_begin(CallbackInfo ci) {
        Probes.begin(Probes.LIGHT_SECTIONS);
    }
    @Inject(method="m_194212_", at=@At("RETURN"))
    private void mooncake$light_sections_end(CallbackInfo ci) {
        Probes.end(Probes.LIGHT_SECTIONS);
    }
}
