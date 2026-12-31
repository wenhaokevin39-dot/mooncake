package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.world.level.chunk.LevelChunk.class, remap=false)
abstract class ChunkData {
    @Inject(method="m_187971_", at=@At("HEAD"))
    private void mooncake$chunk_data_begin(CallbackInfo ci) {
        Probes.begin(Probes.CHUNK_DATA);
    }
    @Inject(method="m_187971_", at=@At("RETURN"))
    private void mooncake$chunk_data_end(CallbackInfo ci) {
        Probes.end(Probes.CHUNK_DATA);
    }
}
