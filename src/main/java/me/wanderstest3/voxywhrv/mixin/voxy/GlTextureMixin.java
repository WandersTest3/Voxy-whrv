package me.wanderstest3.voxywhrv.mixin.voxy;

import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import org.lwjgl.opengl.GL45C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets={"me.cortex.voxy.client.core.gl.GlTexture"})
public abstract class GlTextureMixin {
    @Unique
    private static boolean voxywhrv$logged;
    @Shadow
    @Final
    public int id;

    @Inject(method={"store"}, at={@At(value="RETURN")})
    private void voxywhrv$depthFilter(int format, int levels, int width, int height, CallbackInfoReturnable<?> cir) {
        if (!WhrvConfig.depthNearest() || levels > 1) {
            return;
        }
        switch (format) {
            case 33189:
            case 33190:
            case 33191:
            case 35056:
            case 36012:
            case 36013: {
                GL45C.glTextureParameteri((int)this.id, 10241, 9728);
                GL45C.glTextureParameteri((int)this.id, 10240, 9728);
                if (voxywhrv$logged) break;
                voxywhrv$logged = true;
                WhrvEnv.LOGGER.info("Depth textures forced to nearest filtering (GLES depth formats are not filterable)");
                break;
            }
        }
    }
}

