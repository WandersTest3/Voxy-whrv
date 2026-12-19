package me.wanderstest3.voxywhrv.mixin.voxy;

import me.cortex.voxy.client.core.AbstractRenderPipeline;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.wanderstest3.voxywhrv.WhrvProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.core.NormalRenderPipeline"})
public abstract class NormalRenderPipelineMixin {
    @Shadow
    private GlTexture colourTex;
    @Shadow
    private GlTexture colourSSAOTex;

    @Inject(method={"finish"}, at={@At(value="HEAD")})
    private void voxywhrv$probe(Viewport<?> viewport, int sourceDepthTexture, int outputFramebuffer, int srcWidth, int srcHeight, CallbackInfo ci) {
        if (!WhrvProbe.pending() || this.colourTex == null) {
            return;
        }
        AbstractRenderPipeline self = (AbstractRenderPipeline)(Object)this;
        WhrvProbe.beginOutput(outputFramebuffer, srcWidth, srcHeight);
        WhrvProbe.run(sourceDepthTexture, self.fb.getDepthTex().id, viewport.depthBoundingBuffer.getDepthTex().id, this.colourTex.id, this.colourSSAOTex.id, this.colourTex.getWidth(), this.colourTex.getHeight());
    }

    @Inject(method={"finish"}, at={@At(value="TAIL")})
    private void voxywhrv$probeOutput(CallbackInfo ci) {
        WhrvProbe.endOutput();
    }
}

