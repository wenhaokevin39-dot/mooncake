package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.ClientPacketListener.class, remap=false)
abstract class UnloadPackets {
    @Inject(method="m_194252_", at=@At("HEAD"))
    private void mooncake$unload_queue_begin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD_QUEUE);
    }
    @Inject(method="m_194252_", at=@At("RETURN"))
    private void mooncake$unload_queue_end(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD_QUEUE);
    }
}
