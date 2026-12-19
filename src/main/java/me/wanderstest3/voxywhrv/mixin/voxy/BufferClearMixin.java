package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.hierachical.HierarchicalOcclusionTraverser", "me.cortex.voxy.client.core.gl.Capabilities"})
public abstract class BufferClearMixin {
    @WrapOperation(method={"*"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45;nglClearNamedBufferSubData(IIJJIIJ)V")}, require=0)
    private static void voxywhrv$clearGl45(int buffer, int internalFormat, long offset, long length, int format, int type, long data, Operation<Void> original) {
        if (WhrvBuffers.emulate()) {
            WhrvBuffers.clear(buffer, offset, length, format, type, data);
        } else {
            original.call(buffer, internalFormat, offset, length, format, type, data);
        }
    }

    @WrapOperation(method={"*"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;nglClearNamedBufferSubData(IIJJIIJ)V")}, require=0)
    private static void voxywhrv$clearGl45c(int buffer, int internalFormat, long offset, long length, int format, int type, long data, Operation<Void> original) {
        if (WhrvBuffers.emulate()) {
            WhrvBuffers.clear(buffer, offset, length, format, type, data);
        } else {
            original.call(buffer, internalFormat, offset, length, format, type, data);
        }
    }
}

