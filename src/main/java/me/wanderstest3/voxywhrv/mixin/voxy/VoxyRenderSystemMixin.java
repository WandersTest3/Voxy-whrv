package me.wanderstest3.voxywhrv.mixin.voxy;

import java.util.ArrayList;
import me.cortex.voxy.client.core.VoxyRenderSystem;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.wanderstest3.voxywhrv.WhrvCull;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvGpuIndirect;
import me.wanderstest3.voxywhrv.WhrvIndirect;
import me.wanderstest3.voxywhrv.WhrvLogs;
import me.wanderstest3.voxywhrv.WhrvProbe;
import me.wanderstest3.voxywhrv.WhrvStatus;
import me.wanderstest3.voxywhrv.WhrvTrace;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.client.core.VoxyRenderSystem"})
public abstract class VoxyRenderSystemMixin {
    @Unique
    private static long voxywhrv$lastReport;
    @Unique
    private static long voxywhrv$frames;
    @Unique
    private static long voxywhrv$nullViewport;

    @Inject(method={"<init>"}, at={@At(value="RETURN")})
    private void voxywhrv$created(CallbackInfo ci) {
        WhrvTrace.rearm("Voxy render system created");
    }

    @Inject(method={"shutdown"}, at={@At(value="HEAD")})
    private void voxywhrv$beforeShutdown(CallbackInfo ci) {
        GL11C.glFinish();
        WhrvTrace.rearm("Voxy render system shutting down, GPU idle");
    }

    @Inject(method={"shutdown"}, at={@At(value="TAIL")})
    private void voxywhrv$afterShutdown(CallbackInfo ci) {
        GL11C.glFinish();
        WhrvIndirect.reset();
        WhrvGpuIndirect.reset();
        WhrvEnv.LOGGER.info("Voxy render system shut down, GPU idle and cached draw state cleared");
    }

    @Inject(method={"renderOpaque"}, at={@At(value="HEAD")})
    private void voxywhrv$count(Viewport<?> viewport, int depth, int colour, CallbackInfo ci) {
        if (viewport == null) {
            ++voxywhrv$nullViewport;
        }
    }

    @Inject(method={"renderOpaque"}, at={@At(value="TAIL")})
    private void voxywhrv$report(Viewport<?> viewport, int depth, int colour, CallbackInfo ci) {
        ++voxywhrv$frames;
        WhrvTrace.endFrame();
        long now = System.currentTimeMillis();
        if (now - voxywhrv$lastReport < 10000L) {
            return;
        }
        voxywhrv$lastReport = now;
        WhrvCull.requestSnapshot();
        WhrvProbe.request();
        WhrvLogs.copyLatest();
        try {
            int error = GL11C.glGetError();
            ArrayList debug = new ArrayList();
            ((VoxyRenderSystem)(Object)this).addDebugInfo(debug);
            VoxyInstance instance = VoxyCommon.getInstance();
            if (instance != null) {
                instance.addDebug(debug);
            }
            WhrvEnv.LOGGER.info("Voxy status: frames={} nullViewport={} indirect calls={} skipped={} draws={} last={} glError={} | gpu: {} | probe: {} | {}", voxywhrv$frames, voxywhrv$nullViewport, WhrvStatus.indirectCalls, WhrvStatus.indirectSkipped, WhrvStatus.indirectDraws, WhrvStatus.lastDrawCount, error, WhrvCull.snapshot, WhrvProbe.result, String.join(" | ", debug));
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Voxy status report failed", t);
        }
    }
}

