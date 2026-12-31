package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.network.Connection.class, remap=false)
abstract class Network {
    @Inject(method="m_129483_", at=@At("HEAD"))
    private void mooncake$tick_connection_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_CONNECTION);
    }
    @Inject(method="m_129483_", at=@At("RETURN"))
    private void mooncake$tick_connection_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_CONNECTION);
    }
}
