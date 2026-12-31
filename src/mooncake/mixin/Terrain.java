package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.renderer.LevelRenderer.class, remap=false)
abstract class Terrain {
    @Inject(method="m_109501_", at=@At("HEAD"))
    private void mooncake$section_dirty_begin(CallbackInfo ci) {
        Probes.begin(Probes.SECTION_DIRTY);
    }
    @Inject(method="m_109501_", at=@At("RETURN"))
    private void mooncake$section_dirty_end(CallbackInfo ci) {
        Probes.end(Probes.SECTION_DIRTY);
    }
}
