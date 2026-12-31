package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=net.minecraft.client.multiplayer.ClientPacketListener.class, remap=false)
abstract class Packets {
    @Inject(method="m_183388_", at=@At("HEAD"))
    private void mooncake$chunkbegin(CallbackInfo ci) {
        Probes.begin(Probes.CHUNK);
    }

    @Inject(method="m_183388_", at=@At("RETURN"))
    private void mooncake$chunkend(CallbackInfo ci) {
        Probes.end(Probes.CHUNK);
    }

    @Inject(method="m_5729_", at=@At("HEAD"))
    private void mooncake$unloadbegin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD);
    }

    @Inject(method="m_5729_", at=@At("RETURN"))
    private void mooncake$unloadend(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD);
    }
}
