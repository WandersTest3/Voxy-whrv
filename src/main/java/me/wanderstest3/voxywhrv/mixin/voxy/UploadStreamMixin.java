package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvBuffers;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvStatus;
import me.wanderstest3.voxywhrv.WhrvTrace;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL31C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.rendering.util.UploadStream"})
public abstract class UploadStreamMixin {
    @Shadow
    public abstract long getBaseAddress();

    @Shadow
    public abstract int getRawBufferId();

    @Unique
    private static int voxywhrv$traced;
    @Unique
    private static int voxywhrv$rejected;
    @Unique
    private static boolean voxywhrv$directLogged;

    @WrapOperation(method={"rawUploadAddress", "commit"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/GL45C;glFlushMappedNamedBufferRange(IJJ)V")})
    private void voxywhrv$flush(int buffer, long offset, long length, Operation<Void> original) {
        boolean trace = voxywhrv$traced < 6;
        if (trace) {
            WhrvTrace.minecraftStep("upload flush " + offset + "+" + length);
        }
        if (!WhrvBuffers.flush(buffer, offset, length)) {
            original.call(buffer, offset, length);
        }
        if (trace) {
            WhrvTrace.minecraftStep("upload flush done");
        }
    }

    @WrapOperation(method={"commit"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/ARBDirectStateAccess;glCopyNamedBufferSubData(IIJJJ)V")})
    private void voxywhrv$copy(int source, int target, long sourceOffset, long targetOffset, long size, Operation<Void> original) {
        if (!WhrvStatus.glesMode) {
            original.call(source, target, sourceOffset, targetOffset, size);
            return;
        }
        boolean trace = voxywhrv$traced < 6;
        if (trace) {
            ++voxywhrv$traced;
            WhrvTrace.minecraftStep("upload copy " + source + "->" + target + " " + sourceOffset + "->" + targetOffset + " size " + size);
        }
        int previousWrite = GL11C.glGetInteger(36663);
        GL15C.glBindBuffer(36663, target);
        long targetSize = GL15C.glGetBufferParameteri(36663, 34660) & 0xFFFFFFFFL;
        boolean direct = source == this.getRawBufferId();
        long sourceSize = Long.MAX_VALUE;
        int previousRead = 0;
        if (!direct) {
            previousRead = GL11C.glGetInteger(36662);
            GL15C.glBindBuffer(36662, source);
            sourceSize = GL15C.glGetBufferParameteri(36662, 34660) & 0xFFFFFFFFL;
        }
        if (size <= 0L || sourceOffset < 0L || targetOffset < 0L || sourceOffset + size > sourceSize || targetOffset + size > targetSize) {
            if (voxywhrv$rejected++ < 8) {
                WhrvEnv.LOGGER.warn("Skipped out of range upload copy {} -> {} ({} -> {}, {} bytes, buffer sizes {} / {})", source, target, sourceOffset, targetOffset, size, sourceSize, targetSize);
            }
        } else if (direct) {
            if (!voxywhrv$directLogged) {
                voxywhrv$directLogged = true;
                WhrvEnv.LOGGER.info("Voxy uploads written from CPU memory (GPU copies out of the mapped upload buffer are avoided)");
            }
            GL15C.nglBufferSubData(36663, targetOffset, size, this.getBaseAddress() + sourceOffset);
        } else {
            GL31C.glCopyBufferSubData(36662, 36663, sourceOffset, targetOffset, size);
        }
        if (!direct) {
            GL15C.glBindBuffer(36662, previousRead);
        }
        GL15C.glBindBuffer(36663, previousWrite);
        if (trace) {
            WhrvTrace.minecraftStep("upload copy done");
        }
    }
}
