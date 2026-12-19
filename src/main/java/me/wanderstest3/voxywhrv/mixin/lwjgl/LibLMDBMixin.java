package me.wanderstest3.voxywhrv.mixin.lwjgl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import me.wanderstest3.voxywhrv.WhrvNatives;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets={"org.lwjgl.util.lmdb.LibLMDB"})
public abstract class LibLMDBMixin {
    @WrapOperation(method={"<clinit>"}, at={@At(value="INVOKE", target="Lorg/lwjgl/system/Library;loadSystem(Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;)V")})
    private static void voxywhrv$loadSystem(Consumer<String> load, Consumer<String> loadLibrary, Class<?> context, String module, String name, Operation<Void> original) {
        if (!WhrvNatives.loadWith(load, "liblwjgl_lmdb.so")) {
            original.call(load, loadLibrary, context, module, name);
        }
    }
}

