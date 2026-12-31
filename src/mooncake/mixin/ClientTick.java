package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.Minecraft.class, remap=false)
abstract class ClientTick {
    @Inject(method="m_91398_", at=@At("HEAD"))
    private void mooncake$tick_full_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_FULL);
    }
    @Inject(method="m_91398_", at=@At("RETURN"))
    private void mooncake$tick_full_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_FULL);
    }
    @Inject(method="m_91398_", at=@At(value="INVOKE", target="Lnet/minecraftforge/event/ForgeEventFactory;onPreClientTick()V", shift=At.Shift.BEFORE))
    private void mooncake$tick_pre_event_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_PRE_EVENT);
    }
    @Inject(method="m_91398_", at=@At(value="INVOKE", target="Lnet/minecraftforge/event/ForgeEventFactory;onPreClientTick()V", shift=At.Shift.AFTER))
    private void mooncake$tick_pre_event_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_PRE_EVENT);
    }
    @Inject(method="m_91398_", at=@At(value="INVOKE", target="Lnet/minecraftforge/event/ForgeEventFactory;onPostClientTick()V", shift=At.Shift.BEFORE))
    private void mooncake$tick_post_event_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_POST_EVENT);
    }
    @Inject(method="m_91398_", at=@At(value="INVOKE", target="Lnet/minecraftforge/event/ForgeEventFactory;onPostClientTick()V", shift=At.Shift.AFTER))
    private void mooncake$tick_post_event_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_POST_EVENT);
    }
}
