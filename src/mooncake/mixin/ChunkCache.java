package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.ClientChunkCache.class, remap=false)
abstract class ChunkCache {
    @Inject(method="m_194116_", at=@At("HEAD"))
    private void mooncake$chunk_apply_begin(CallbackInfoReturnable<?> ci) {
        Probes.begin(Probes.CHUNK_APPLY);
    }
    @Inject(method="m_194116_", at=@At("RETURN"))
    private void mooncake$chunk_apply_end(CallbackInfoReturnable<?> ci) {
        Probes.end(Probes.CHUNK_APPLY);
    }
    @Inject(method="m_194116_", at=@At(value="INVOKE", target="Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z", shift=At.Shift.BEFORE))
    private void mooncake$chunk_load_event_begin(CallbackInfoReturnable<?> ci) {
        Probes.begin(Probes.CHUNK_LOAD_EVENT);
    }
    @Inject(method="m_194116_", at=@At(value="INVOKE", target="Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z", shift=At.Shift.AFTER))
    private void mooncake$chunk_load_event_end(CallbackInfoReturnable<?> ci) {
        Probes.end(Probes.CHUNK_LOAD_EVENT);
    }
    @Inject(method="m_104455_", at=@At(value="INVOKE", target="Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z", shift=At.Shift.BEFORE))
    private void mooncake$chunk_unload_event_begin(CallbackInfo ci) {
        Probes.begin(Probes.CHUNK_UNLOAD_EVENT);
    }
    @Inject(method="m_104455_", at=@At(value="INVOKE", target="Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z", shift=At.Shift.AFTER))
    private void mooncake$chunk_unload_event_end(CallbackInfo ci) {
        Probes.end(Probes.CHUNK_UNLOAD_EVENT);
    }
}
