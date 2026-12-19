package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvIndirect;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.bounding.BoundRenderer"})
public abstract class BoundRendererMixin {
    @WrapOperation(method={"renderInner"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL42;glDrawElementsInstancedBaseInstance(IIIJII)V")})
    private void voxywhrv$baseInstance(int mode, int count, int type, long indices, int instances, int baseInstance, Operation<Void> original) {
        if (WhrvStatus.glesMode) {
            WhrvIndirect.drawElementsInstancedBaseInstance(mode, count, type, indices, instances, baseInstance);
        } else {
            original.call(mode, count, type, indices, instances, baseInstance);
        }
    }
}

