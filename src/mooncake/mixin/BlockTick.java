package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.world.level.Level.class, remap=false)
abstract class BlockTick {
    @Inject(method="m_46463_", at=@At("HEAD"))
    private void mooncake$tick_block_entities_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_BLOCK_ENTITIES);
    }
    @Inject(method="m_46463_", at=@At("RETURN"))
    private void mooncake$tick_block_entities_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_BLOCK_ENTITIES);
    }
}
