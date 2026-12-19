package me.wanderstest3.voxywhrv.mixin.voxy;

import me.wanderstest3.voxywhrv.WhrvChatFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets={"me.cortex.voxy.common.Logger"})
public abstract class LoggerMixin {
    @Inject(method={"showInHUD"}, at={@At(value="HEAD")}, cancellable=true)
    private static void voxywhrv$filterChat(String message, CallbackInfo ci) {
        if (!WhrvChatFilter.allow(message)) {
            ci.cancel();
        }
    }
}

