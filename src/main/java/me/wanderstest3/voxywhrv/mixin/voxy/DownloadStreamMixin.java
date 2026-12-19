package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.cortex.voxy.client.core.rendering.util.DownloadStream;
import me.wanderstest3.voxywhrv.WhrvBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.util.DownloadStream"})
public abstract class DownloadStreamMixin {
    @WrapOperation(method={"tick"}, at={@At(value="INVOKE", target="Lme/cortex/voxy/client/core/rendering/util/DownloadStream$DownloadResultConsumer;consume(JJ)V")})
    private void voxywhrv$pull(DownloadStream.DownloadResultConsumer consumer, long address, long size, Operation<Void> original) {
        WhrvBuffers.pullAddress(address, size);
        original.call(consumer, address, size);
    }
}

