package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.MultiPlayerGameMode.class, remap=false)
abstract class GameMode {
    @Inject(method="m_105287_", at=@At("HEAD"))
    private void mooncake$tick_gamemode_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_GAMEMODE);
    }
    @Inject(method="m_105287_", at=@At("RETURN"))
    private void mooncake$tick_gamemode_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_GAMEMODE);
    }
}
