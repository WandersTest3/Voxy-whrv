package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvGL;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.core.gl.Capabilities"})
public abstract class CapabilitiesMixin {
    @ModifyExpressionValue(method={"<init>"}, at={@At(value="FIELD", target="Lorg/lwjgl/opengl/GLCapabilities;glMultiDrawElementsIndirectCountARB:J", opcode=180)})
    private long voxywhrv$indirectCount(long arbAddress) {
        WhrvEnv.LOGGER.info("Voxy capability probe: running shader tests");
        return WhrvGL.resolveIndirectCount(arbAddress);
    }

    @Inject(method={"<init>"}, at={@At(value="RETURN")})
    private void voxywhrv$probeDone(CallbackInfo ci) {
        WhrvEnv.LOGGER.info("Voxy capability probe finished");
    }
}

