package mooncake.mixin;

import mooncake.Probes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap=false)
abstract class Embeddium {
    @Inject(method="scheduleRebuild(IIIZ)V", at=@At("HEAD"))
    private void mooncake$mesh_schedule_begin(CallbackInfo ci) {
        Probes.begin(Probes.MESH_SCHEDULE);
    }
    @Inject(method="scheduleRebuild(IIIZ)V", at=@At("RETURN"))
    private void mooncake$mesh_schedule_end(CallbackInfo ci) {
        Probes.end(Probes.MESH_SCHEDULE);
    }
    @Inject(method="updateChunks(Z)V", at=@At("HEAD"))
    private void mooncake$mesh_update_begin(CallbackInfo ci) {
        Probes.begin(Probes.MESH_UPDATE);
    }
    @Inject(method="updateChunks(Z)V", at=@At("RETURN"))
    private void mooncake$mesh_update_end(CallbackInfo ci) {
        Probes.end(Probes.MESH_UPDATE);
    }
    @Inject(method="uploadChunks()V", at=@At("HEAD"))
    private void mooncake$mesh_upload_begin(CallbackInfo ci) {
        Probes.begin(Probes.MESH_UPLOAD);
    }
    @Inject(method="uploadChunks()V", at=@At("RETURN"))
    private void mooncake$mesh_upload_end(CallbackInfo ci) {
        Probes.end(Probes.MESH_UPLOAD);
    }
    @Inject(method="createRebuildTask", at=@At("HEAD"))
    private void mooncake$mesh_create_begin(CallbackInfoReturnable<?> ci) {
        Probes.begin(Probes.MESH_CREATE);
    }
    @Inject(method="createRebuildTask", at=@At("RETURN"))
    private void mooncake$mesh_create_end(CallbackInfoReturnable<?> ci) {
        Probes.end(Probes.MESH_CREATE);
    }
}
