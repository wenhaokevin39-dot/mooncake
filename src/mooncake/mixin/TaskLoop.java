package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.util.thread.BlockableEventLoop.class, remap=false)
abstract class TaskLoop {
    @Inject(method="m_6367_", at=@At("HEAD"))
    private void mooncake$task_begin(CallbackInfo ci) {
        Probes.begin(Probes.TASK);
    }
    @Inject(method="m_6367_", at=@At("RETURN"))
    private void mooncake$task_end(Runnable task,CallbackInfo ci) {
        Probes.end(Probes.TASK,task);
    }
}
