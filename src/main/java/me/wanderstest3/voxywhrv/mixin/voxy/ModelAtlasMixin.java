package me.wanderstest3.voxywhrv.mixin.voxy;

import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets={"me.cortex.voxy.client.core.RenderResourceReuse"})
public abstract class ModelAtlasMixin {
    @Unique
    private static boolean voxywhrv$logged;

    @ModifyArg(method={"getOrCreateModelStoreTextureAtlas"}, at=@At(value="INVOKE", target="Lme/cortex/voxy/client/core/gl/GlTexture;store(IIII)Lme/cortex/voxy/client/core/gl/GlTexture;"), index=3)
    private static int voxywhrv$atlasHeight(int height) {
        if (!WhrvStatus.glesMode) {
            return height;
        }
        int rows = WhrvConfig.modelAtlasRows();
        int reduced = Math.min(height, rows * 32);
        if (!voxywhrv$logged) {
            voxywhrv$logged = true;
            WhrvEnv.LOGGER.info("Voxy model texture atlas reduced to {} rows ({} models, {} MB instead of {} MB)", rows, rows * 256, (long)12288 * reduced * 4L * 4L / 3L / 1048576L, (long)12288 * height * 4L * 4L / 3L / 1048576L);
        }
        return reduced;
    }
}
