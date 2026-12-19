package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvBuffers;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.gl.GlBuffer"})
public abstract class GlBufferMixin {
    @Shadow
    @Final
    private long size;

    @WrapOperation(method={"<init>(JIZJ)V"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;nglNamedBufferStorage(IJJI)V")})
    private void voxywhrv$storage(int buffer, long size, long data, int flags, Operation<Void> original) {
        int storageFlags = WhrvStatus.glesMode ? flags | 256 : flags;
        WhrvBuffers.storage(buffer, size, data, storageFlags, () -> original.call(buffer, size, data, storageFlags));
    }

    @WrapOperation(method={"zero", "fill"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;nglClearNamedBufferData(IIIIJ)V")})
    private void voxywhrv$clear(int buffer, int internalFormat, int format, int type, long data, Operation<Void> original) {
        if (WhrvBuffers.emulate()) {
            WhrvBuffers.clear(buffer, 0L, this.size, format, type, data);
        } else {
            original.call(buffer, internalFormat, format, type, data);
        }
    }

    @WrapOperation(method={"zeroRange"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;nglClearNamedBufferSubData(IIJJIIJ)V")})
    private void voxywhrv$clearRange(int buffer, int internalFormat, long offset, long length, int format, int type, long data, Operation<Void> original) {
        if (WhrvBuffers.emulate()) {
            WhrvBuffers.clear(buffer, offset, length, format, type, data);
        } else {
            original.call(buffer, internalFormat, offset, length, format, type, data);
        }
    }
}

