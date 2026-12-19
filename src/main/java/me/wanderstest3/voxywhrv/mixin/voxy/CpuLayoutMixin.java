package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.cortex.voxy.common.util.cpu.CpuLayout;
import me.wanderstest3.voxywhrv.WhrvEnv;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value={CpuLayout.class})
public abstract class CpuLayoutMixin {
    @WrapOperation(method={"<clinit>"}, at={@At(value="INVOKE", target="Lme/cortex/voxy/common/util/cpu/CpuLayout;generateCoreLayoutLinux()[Lme/cortex/voxy/common/util/cpu/CpuLayout$Core;")})
    private static CpuLayout.Core[] voxywhrv$safeLayout(Operation<CpuLayout.Core[]> original) {
        try {
            return (CpuLayout.Core[])original.call(new Object[0]);
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("CPU layout unavailable on this device, using availableProcessors", t);
            return null;
        }
    }
}

