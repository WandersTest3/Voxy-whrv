package me.wanderstest3.voxywhrv.mixin.voxy;

import me.wanderstest3.voxywhrv.WhrvTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.util.HiZBuffer", "me.cortex.voxy.client.core.rendering.hierachical.HierarchicalOcclusionTraverser", "me.cortex.voxy.client.core.NormalRenderPipeline", "me.cortex.voxy.client.core.SSAO", "me.cortex.voxy.client.core.rendering.section.backend.mdic.MDICSectionRenderer"})
public abstract class TraceMixin {
    @Inject(method={"buildMipChain"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$hiz(CallbackInfo ci) {
        WhrvTrace.step("HiZ build");
    }

    @Inject(method={"doTraversal"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$traversal(CallbackInfo ci) {
        WhrvTrace.step("traversal");
    }

    @Inject(method={"setup"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$setup(CallbackInfoReturnable<Integer> cir) {
        WhrvTrace.step("pipeline setup");
    }

    @Inject(method={"postOpaquePreTranslucent"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$postOpaque(CallbackInfo ci) {
        WhrvTrace.step("post opaque");
    }

    @Inject(method={"finish"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$finish(CallbackInfo ci) {
        WhrvTrace.step("final blit");
    }

    @Inject(method={"computeSSAO"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$ssao(CallbackInfo ci) {
        WhrvTrace.step("SSAO");
    }

    @Inject(method={"renderOpaque"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$opaque(CallbackInfo ci) {
        WhrvTrace.step("opaque terrain");
    }

    @Inject(method={"buildDrawCalls"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$drawCalls(CallbackInfo ci) {
        WhrvTrace.step("draw call build");
    }

    @Inject(method={"renderTemporal"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$temporal(CallbackInfo ci) {
        WhrvTrace.step("temporal terrain");
    }

    @Inject(method={"renderTranslucent"}, at={@At(value="HEAD")}, require=0)
    private void voxywhrv$translucent(CallbackInfo ci) {
        WhrvTrace.step("translucent terrain");
    }

    @Inject(method={"finish"}, at={@At(value="TAIL")}, require=0)
    private void voxywhrv$finishDone(CallbackInfo ci) {
        WhrvTrace.step("final blit done");
    }
}

