package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher.class, remap=false)
abstract class Blocks {
    @Inject(method="m_112267_", at=@At("HEAD"))
    private void mooncake$blockbegin(CallbackInfo ci) {
        Probes.begin(Probes.BLOCK);
    }

    @Inject(method="m_112267_", at=@At("RETURN"))
    private void mooncake$blockend(CallbackInfo ci) {
        Probes.end(Probes.BLOCK);
    }
}
