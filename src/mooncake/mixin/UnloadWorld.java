package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=net.minecraft.client.multiplayer.ClientLevel.class, remap=false)
abstract class UnloadWorld {
    @Inject(method="m_104665_", at=@At("HEAD"))
    private void mooncake$unload_world_begin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD_WORLD);
    }
    @Inject(method="m_104665_", at=@At("RETURN"))
    private void mooncake$unload_world_end(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD_WORLD);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/chunk/LevelChunk;m_187957_()V", shift=At.Shift.BEFORE))
    private void mooncake$unload_blocks_begin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD_BLOCKS);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/chunk/LevelChunk;m_187957_()V", shift=At.Shift.AFTER))
    private void mooncake$unload_blocks_end(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD_BLOCKS);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/lighting/LevelLightEngine;m_9335_(Lnet/minecraft/world/level/ChunkPos;Z)V", shift=At.Shift.BEFORE))
    private void mooncake$unload_light_begin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD_LIGHT);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/lighting/LevelLightEngine;m_9335_(Lnet/minecraft/world/level/ChunkPos;Z)V", shift=At.Shift.AFTER))
    private void mooncake$unload_light_end(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD_LIGHT);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/entity/TransientEntitySectionManager;m_157658_(Lnet/minecraft/world/level/ChunkPos;)V", shift=At.Shift.BEFORE))
    private void mooncake$unload_entities_begin(CallbackInfo ci) {
        Probes.begin(Probes.UNLOAD_ENTITIES);
    }
    @Inject(method="m_104665_", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/entity/TransientEntitySectionManager;m_157658_(Lnet/minecraft/world/level/ChunkPos;)V", shift=At.Shift.AFTER))
    private void mooncake$unload_entities_end(CallbackInfo ci) {
        Probes.end(Probes.UNLOAD_ENTITIES);
    }
}
