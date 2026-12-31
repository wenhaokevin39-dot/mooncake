package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.ClientLevel.class, remap=false)
abstract class LevelTick {
    @Inject(method="m_194141_", at=@At("HEAD"))
    private void mooncake$light_queue_begin(CallbackInfo ci) {
        Probes.begin(Probes.LIGHT_QUEUE);
    }
    @Inject(method="m_194141_", at=@At("RETURN"))
    private void mooncake$light_queue_end(CallbackInfo ci) {
        Probes.end(Probes.LIGHT_QUEUE);
    }
    @Inject(method="m_171649_", at=@At("HEAD"))
    private void mooncake$chunk_notify_begin(CallbackInfo ci) {
        Probes.begin(Probes.CHUNK_NOTIFY);
    }
    @Inject(method="m_171649_", at=@At("RETURN"))
    private void mooncake$chunk_notify_end(CallbackInfo ci) {
        Probes.end(Probes.CHUNK_NOTIFY);
    }
    @Inject(method="m_104726_", at=@At("HEAD"))
    private void mooncake$tick_world_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_WORLD);
    }
    @Inject(method="m_104726_", at=@At("RETURN"))
    private void mooncake$tick_world_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_WORLD);
    }
    @Inject(method="m_104804_", at=@At("HEAD"))
    private void mooncake$tick_entities_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_ENTITIES);
    }
    @Inject(method="m_104804_", at=@At("RETURN"))
    private void mooncake$tick_entities_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_ENTITIES);
    }
    @Inject(method="m_104639_", at=@At("HEAD"))
    private void mooncake$tick_entity_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_ENTITY);
    }
    @Inject(method="m_104639_", at=@At("RETURN"))
    private void mooncake$tick_entity_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_ENTITY);
    }
    @Inject(method="m_104784_", at=@At("HEAD"))
    private void mooncake$tick_animate_begin(CallbackInfo ci) {
        Probes.begin(Probes.TICK_ANIMATE);
    }
    @Inject(method="m_104784_", at=@At("RETURN"))
    private void mooncake$tick_animate_end(CallbackInfo ci) {
        Probes.end(Probes.TICK_ANIMATE);
    }
}
