package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=com.mojang.blaze3d.systems.RenderSystem.class, remap=false)
abstract class Swap {
    @Inject(method="flipFrame(J)V", at=@At(value="INVOKE",
        target="Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", shift=At.Shift.BEFORE))
    private static void mooncake$swapbegin(CallbackInfo ci) {
        Probes.begin(Probes.SWAP);
    }

    @Inject(method="flipFrame(J)V", at=@At(value="INVOKE",
        target="Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", shift=At.Shift.AFTER))
    private static void mooncake$swapend(CallbackInfo ci) {
        Probes.end(Probes.SWAP);
    }
}
