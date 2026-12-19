package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jpountz.lz4.LZ4Factory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"me.cortex.voxy.common.config.compressors.LZ4Compressor"})
public abstract class LZ4CompressorMixin {
    @WrapOperation(method={"<init>"}, at={@At(value="INVOKE", target="Lnet/jpountz/lz4/LZ4Factory;nativeInstance()Lnet/jpountz/lz4/LZ4Factory;")})
    private LZ4Factory voxywhrv$javaFactory(Operation<LZ4Factory> original) {
        return LZ4Factory.fastestJavaInstance();
    }
}

