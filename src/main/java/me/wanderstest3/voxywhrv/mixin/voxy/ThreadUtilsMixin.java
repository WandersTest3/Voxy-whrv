package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.system.SharedLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.common.util.ThreadUtils"})
public abstract class ThreadUtilsMixin {
    @WrapOperation(method={"<clinit>"}, at={@At(value="INVOKE", target="Lorg/lwjgl/system/APIUtil;apiCreateLibrary(Ljava/lang/String;)Lorg/lwjgl/system/SharedLibrary;")})
    private static SharedLibrary voxywhrv$bionicLibc(String name, Operation<SharedLibrary> original) {
        try {
            return (SharedLibrary)original.call("libc.so");
        }
        catch (Throwable t) {
            throw new IllegalStateException("Bionic libc.so could not be opened, thread affinity disabled", t);
        }
    }
}

