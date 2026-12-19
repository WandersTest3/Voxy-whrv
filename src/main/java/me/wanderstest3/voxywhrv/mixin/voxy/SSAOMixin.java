package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvSsao;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.lwjgl.opengl.GL42C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.core.SSAO"})
public abstract class SSAOMixin {
    @WrapOperation(method={"<init>(Lme/cortex/voxy/client/core/RenderProperties;ZI)V"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL33C;glSamplerParameteri(III)V")})
    private void voxywhrv$nearestDepth(int sampler, int pname, int param, Operation<Void> original) {
        int value = param;
        if (WhrvConfig.depthNearest() && (pname == 10241 || pname == 10240)) {
            value = switch (param) {
                case 9729 -> 9728;
                case 9985, 9986, 9987 -> 9984;
                default -> param;
            };
        }
        original.call(sampler, pname, value);
    }

    @Inject(method={"computeSSAO"}, at={@At(value="HEAD")}, cancellable=true)
    private void voxywhrv$bypass(Viewport<?> viewport, GlTexture colourOut, GlTexture colourIn, GlTexture depth, int sourceDepth, CallbackInfo ci) {
        if (WhrvSsao.bypass()) {
            WhrvSsao.resolve(colourIn.id, colourOut.id, depth.id, colourIn.getWidth(), colourIn.getHeight());
            ci.cancel();
        }
    }

    @Inject(method={"computeSSAO"}, at={@At(value="TAIL")})
    private void voxywhrv$barrier(CallbackInfo ci) {
        if (WhrvStatus.glesMode) {
            GL42C.glMemoryBarrier(1064);
            GL42C.glBindImageTexture(0, 0, 0, false, 0, 35000, 32856);
        }
    }
}

