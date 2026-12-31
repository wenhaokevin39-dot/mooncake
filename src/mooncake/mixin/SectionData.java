package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.world.level.chunk.LevelChunkSection.class, remap=false)
abstract class SectionData {
    @Inject(method="m_63004_", at=@At("HEAD"))
    private void mooncake$section_read_begin(CallbackInfo ci) {
        Probes.begin(Probes.SECTION_READ);
    }
    @Inject(method="m_63004_", at=@At("RETURN"))
    private void mooncake$section_read_end(CallbackInfo ci) {
        Probes.end(Probes.SECTION_READ);
    }
}
