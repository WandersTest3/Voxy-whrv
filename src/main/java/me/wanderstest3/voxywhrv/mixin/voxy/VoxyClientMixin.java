package me.wanderstest3.voxywhrv.mixin.voxy;

import me.cortex.voxy.client.core.gl.Capabilities;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvGLBridge;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.VoxyClient"})
public abstract class VoxyClientMixin {
    @Inject(method={"initVoxyClient"}, at={@At(value="HEAD")})
    private static void voxywhrv$bridgeGL(CallbackInfo ci) {
        WhrvGLBridge.patch();
        WhrvEnv.LOGGER.info("Voxy client init starting");
    }

    @Inject(method={"initVoxyClient"}, at={@At(value="RETURN")})
    private static void voxywhrv$report(CallbackInfo ci) {
        WhrvStatus.compute = Capabilities.INSTANCE.compute;
        WhrvStatus.indirectCount = Capabilities.INSTANCE.indirectParameters;
        WhrvStatus.voxyAvailable = VoxyCommon.isAvailable();
        WhrvStatus.voxyChecked = true;
        if (WhrvStatus.voxyAvailable) {
            WhrvEnv.LOGGER.info("Voxy enabled on Android (compute={}, indirectCount={}, subgroup={})", WhrvStatus.compute, WhrvStatus.indirectCount, Capabilities.INSTANCE.subgroup);
        } else {
            WhrvEnv.LOGGER.error("Voxy disabled by the renderer: compute={}, indirectCount={}. Use Zink (Turnip) or MobileGlues with OpenGL 4.6 and compute shaders enabled", WhrvStatus.compute, WhrvStatus.indirectCount);
        }
    }
}

