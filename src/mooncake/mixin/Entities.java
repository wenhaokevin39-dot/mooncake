package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=net.minecraft.client.renderer.entity.EntityRenderDispatcher.class, remap=false)
abstract class Entities {
    @Inject(method="m_114384_", at=@At("HEAD"))
    private void mooncake$entitybegin(CallbackInfo ci) {
        Probes.begin(Probes.ENTITY);
    }

    @Inject(method="m_114384_", at=@At("RETURN"))
    private void mooncake$entityend(CallbackInfo ci) {
        Probes.end(Probes.ENTITY);
    }
}
