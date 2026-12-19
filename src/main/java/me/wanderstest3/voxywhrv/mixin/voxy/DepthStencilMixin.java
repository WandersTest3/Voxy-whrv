package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvSamplers;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.AbstractRenderPipeline"})
public abstract class DepthStencilMixin {
    @Unique
    private static boolean voxywhrv$logged;

    @WrapOperation(method={"transformBlitDepth"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;glBindTextureUnit(II)V")})
    private static void voxywhrv$blitDepthSampler(int unit, int texture, Operation<Void> original) {
        original.call(unit, texture);
        if (WhrvStatus.glesMode) {
            WhrvSamplers.bindDepth(unit);
        }
    }

    @WrapOperation(method={"initDepthStencil"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45;glClearNamedFramebufferfi(IIIFI)V")})
    private void voxywhrv$clear(int framebuffer, int buffer, int drawbuffer, float depth, int stencil, Operation<Void> original) {
        if (!WhrvStatus.glesMode) {
            original.call(framebuffer, buffer, drawbuffer, Float.valueOf(depth), stencil);
            return;
        }
        boolean scissor = GL11C.glIsEnabled(3089);
        if (scissor) {
            GL11C.glDisable(3089);
        }
        GL11C.glDepthMask(true);
        GL11C.glStencilMask(255);
        original.call(framebuffer, buffer, drawbuffer, Float.valueOf(depth), stencil);
        if (scissor) {
            GL11C.glEnable(3089);
        }
        if (!voxywhrv$logged) {
            voxywhrv$logged = true;
            WhrvEnv.LOGGER.info("Voxy depth/stencil clear forced with full write masks (GLES clears respect glDepthMask/glStencilMask)");
        }
    }
}

