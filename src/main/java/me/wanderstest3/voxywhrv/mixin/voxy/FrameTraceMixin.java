package me.wanderstest3.voxywhrv.mixin.voxy;

import me.wanderstest3.voxywhrv.WhrvTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"net.minecraft.client.renderer.GameRenderer", "net.minecraft.client.renderer.LevelRenderer", "me.cortex.voxy.client.core.rendering.util.UploadStream", "me.cortex.voxy.client.core.model.ModelBakerySubsystem"})
public abstract class FrameTraceMixin {
    @Inject(method={"render", "tick", "commit"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$renderStart(CallbackInfo ci) {
        WhrvTrace.minecraftStep(this.getClass().getSimpleName() + " start");
    }

    @Inject(method={"render", "tick", "commit"}, at={@At(value="TAIL")}, require=0)
    private void voxywhrv$renderEnd(CallbackInfo ci) {
        WhrvTrace.minecraftStep(this.getClass().getSimpleName() + " end");
    }
}
