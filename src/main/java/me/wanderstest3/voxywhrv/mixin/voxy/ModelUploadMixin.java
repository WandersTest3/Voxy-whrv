package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvStatus;
import me.wanderstest3.voxywhrv.WhrvTrace;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.client.core.model.ModelFactory$ModelBakeResultUpload"})
public abstract class ModelUploadMixin {
    @Unique
    private static int voxywhrv$count;
    @Unique
    private static boolean voxywhrv$overflowLogged;

    @WrapOperation(method={"upload(Lme/cortex/voxy/client/core/gl/GlBuffer;Lme/cortex/voxy/client/core/gl/GlBuffer;Lme/cortex/voxy/client/core/gl/GlTexture;)V"}, at={@At(value="INVOKE", target="Lorg/lwjgl/opengl/ARBDirectStateAccess;nglTextureSubImage2D(IIIIIIIIJ)V")}, require=0)
    private void voxywhrv$upload(int texture, int level, int x, int y, int width, int height, int format, int type, long pixels, Operation<Void> original) {
        if (!WhrvStatus.glesMode) {
            original.call(texture, level, x, y, width, height, format, type, pixels);
            return;
        }
        int atlasHeight = (WhrvConfig.modelAtlasRows() * 32) >> level;
        if (y + height > atlasHeight) {
            if (!voxywhrv$overflowLogged) {
                voxywhrv$overflowLogged = true;
                WhrvEnv.LOGGER.warn("More block models than the reduced atlas holds (modelAtlasRows={}), extra models keep no texture", WhrvConfig.modelAtlasRows());
            }
            return;
        }
        boolean trace = voxywhrv$count < 3;
        if (trace) {
            WhrvTrace.minecraftStep("model upload " + voxywhrv$count + " level " + level + " begin");
        }
        int previous = GL11C.glGetInteger(32873);
        int unpackBuffer = GL11C.glGetInteger(35055);
        GL15C.glBindBuffer(35052, 0);
        GL11C.glBindTexture(3553, texture);
        GL11C.nglTexSubImage2D(3553, level, x, y, width, height, format, type, pixels);
        GL11C.glBindTexture(3553, previous);
        GL15C.glBindBuffer(35052, unpackBuffer);
        if (trace) {
            WhrvTrace.minecraftStep("model upload " + voxywhrv$count + " level " + level + " end");
            if (level == 0) {
                ++voxywhrv$count;
            }
        }
    }
}
