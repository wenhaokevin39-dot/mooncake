package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.renderer.LevelRenderer.class, remap=false)
abstract class WorldRender {
    @Inject(method="m_109599_", at=@At("HEAD"))
    private void mooncake$level_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.LEVEL_RENDER);
    }
    @Inject(method="m_109599_", at=@At("RETURN"))
    private void mooncake$level_render_end(CallbackInfo ci) {
        Probes.end(Probes.LEVEL_RENDER);
    }
}
