package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=net.minecraft.client.Minecraft.class, remap=false)
abstract class Loop {
    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/Minecraft;m_18699_()V", shift=At.Shift.BEFORE))
    private void mooncake$tasksbegin(CallbackInfo ci) {
        Probes.queue(false);
        Probes.begin(Probes.TASKS);
    }

    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/Minecraft;m_18699_()V", shift=At.Shift.AFTER))
    private void mooncake$tasksend(CallbackInfo ci) {
        Probes.end(Probes.TASKS);
        Probes.queue(true);
    }

    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/pipeline/RenderTarget;m_83938_(II)V", shift=At.Shift.BEFORE))
    private void mooncake$blitbegin(CallbackInfo ci) {
        Probes.begin(Probes.BLIT);
    }

    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/pipeline/RenderTarget;m_83938_(II)V", shift=At.Shift.AFTER))
    private void mooncake$blitend(CallbackInfo ci) {
        Probes.end(Probes.BLIT);
    }

    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/platform/Window;m_85435_()V", shift=At.Shift.BEFORE))
    private void mooncake$displaybegin(CallbackInfo ci) {
        Probes.begin(Probes.DISPLAY);
    }

    @Inject(method="m_91383_(Z)V", at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/platform/Window;m_85435_()V", shift=At.Shift.AFTER))
    private void mooncake$displayend(CallbackInfo ci) {
        Probes.end(Probes.DISPLAY);
    }
}
