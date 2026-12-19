package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.gl.GlPersistentMappedBuffer"})
public abstract class GlPersistentMappedBufferMixin {
    @WrapOperation(method={"<init>"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;glNamedBufferStorage(IJI)V")})
    private void voxywhrv$storage(int buffer, long size, int flags, Operation<Void> original) {
        WhrvBuffers.storage(buffer, size, 0L, flags, () -> original.call(buffer, size, flags));
    }

    @WrapOperation(method={"<init>"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;nglMapNamedBufferRange(IJJI)J")})
    private long voxywhrv$map(int buffer, long offset, long length, int access, Operation<Long> original) {
        long mapped = WhrvBuffers.persistentSupported && WhrvBuffers.storageSupported && !WhrvBuffers.forceShadow(buffer, access) ? (Long)original.call(buffer, offset, length, access) : 0L;
        return WhrvBuffers.map(buffer, offset, length, mapped);
    }

    @WrapOperation(method={"free"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;glUnmapNamedBuffer(I)Z")})
    private boolean voxywhrv$unmap(int buffer, Operation<Boolean> original) {
        if (WhrvBuffers.unmap(buffer)) {
            return true;
        }
        return (Boolean)original.call(buffer);
    }
}

