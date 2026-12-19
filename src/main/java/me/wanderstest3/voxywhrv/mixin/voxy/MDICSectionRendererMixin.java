package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvCull;
import me.wanderstest3.voxywhrv.WhrvGL;
import me.wanderstest3.voxywhrv.WhrvIndirect;
import me.wanderstest3.voxywhrv.WhrvSamplers;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL46C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.section.backend.mdic.MDICSectionRenderer"})
public abstract class MDICSectionRendererMixin {
    @WrapOperation(method={"bindRenderingBuffers"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL15;glBindBuffer(II)V")})
    private void voxywhrv$trackBuffers(int target, int buffer, Operation<Void> original) {
        WhrvIndirect.onBind(target, buffer);
        original.call(target, buffer);
    }

    @WrapOperation(method={"renderTerrain", "renderTranslucent"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/ARBIndirectParameters;glMultiDrawElementsIndirectCountARB(IIJJII)V")})
    private void voxywhrv$indirectCount(int mode, int type, long indirect, long drawCount, int maxDrawCount, int stride, Operation<Void> original) {
        if (WhrvStatus.glesMode) {
            WhrvIndirect.multiDrawElementsIndirectCount(mode, type, indirect, drawCount, maxDrawCount, stride);
        } else if (WhrvGL.CORE_INDIRECT_COUNT) {
            GL46C.glMultiDrawElementsIndirectCount((int)mode, (int)type, (long)indirect, (long)drawCount, (int)maxDrawCount, (int)stride);
        } else {
            original.call(mode, type, indirect, drawCount, maxDrawCount, stride);
        }
    }

    @WrapOperation(method={"buildDrawCalls(Lme/cortex/voxy/client/core/rendering/section/backend/mdic/MDICViewport;)V"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL43;glDrawElementsIndirect(IIJ)V")})
    private void voxywhrv$cull(int mode, int type, long indirect, Operation<Void> original) {
        if (WhrvCull.enabled() && WhrvCull.run()) {
            return;
        }
        WhrvCull.trackCountBuffer();
        original.call(mode, type, indirect);
    }

    @Inject(method={"buildDrawCalls(Lme/cortex/voxy/client/core/rendering/section/backend/mdic/MDICViewport;)V"}, at={@At(value="TAIL")})
    private void voxywhrv$snapshot(CallbackInfo ci) {
        WhrvCull.takeSnapshot();
    }

    @Inject(method={"bindRenderingBuffers"}, at={@At(value="TAIL")})
    private void voxywhrv$depthSampler(CallbackInfo ci) {
        if (WhrvStatus.glesMode) {
            WhrvSamplers.bindDepth(2);
        }
    }

    @Inject(method={"renderTerrain", "renderTranslucent(Lme/cortex/voxy/client/core/rendering/section/backend/mdic/MDICViewport;)V"}, at={@At(value="HEAD")})
    private void voxywhrv$noStencil(CallbackInfo ci) {
        if (WhrvConfig.terrainStencilOff()) {
            GL11C.glDisable(2960);
        }
    }
}

