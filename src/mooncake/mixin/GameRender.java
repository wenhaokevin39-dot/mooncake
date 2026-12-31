package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.renderer.GameRenderer.class, remap=false)
abstract class GameRender {
    @Inject(method="m_109093_", at=@At("HEAD"))
    private void mooncake$game_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.GAME_RENDER);
    }
    @Inject(method="m_109093_", at=@At("RETURN"))
    private void mooncake$game_render_end(CallbackInfo ci) {
        Probes.end(Probes.GAME_RENDER);
    }
    @Inject(method="m_109089_", at=@At("HEAD"))
    private void mooncake$world_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.WORLD_RENDER);
    }
    @Inject(method="m_109089_", at=@At("RETURN"))
    private void mooncake$world_render_end(CallbackInfo ci) {
        Probes.end(Probes.WORLD_RENDER);
    }
    @Inject(method="m_109120_", at=@At("HEAD"))
    private void mooncake$hand_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.HAND_RENDER);
    }
    @Inject(method="m_109120_", at=@At("RETURN"))
    private void mooncake$hand_render_end(CallbackInfo ci) {
        Probes.end(Probes.HAND_RENDER);
    }
    @Inject(method="m_109093_", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/Gui;m_280421_(Lnet/minecraft/client/gui/GuiGraphics;F)V", shift=At.Shift.BEFORE))
    private void mooncake$hud_render_begin(CallbackInfo ci) {
        Probes.begin(Probes.HUD_RENDER);
    }
    @Inject(method="m_109093_", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/Gui;m_280421_(Lnet/minecraft/client/gui/GuiGraphics;F)V", shift=At.Shift.AFTER))
    private void mooncake$hud_render_end(CallbackInfo ci) {
        Probes.end(Probes.HUD_RENDER);
    }
}
