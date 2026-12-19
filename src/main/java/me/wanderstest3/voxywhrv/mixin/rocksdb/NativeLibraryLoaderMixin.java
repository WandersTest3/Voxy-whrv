package me.wanderstest3.voxywhrv.mixin.rocksdb;

import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvNatives;
import me.wanderstest3.voxywhrv.WhrvStatus;
import org.rocksdb.NativeLibraryLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={NativeLibraryLoader.class})
public abstract class NativeLibraryLoaderMixin {
    @Inject(method={"loadLibrary(Ljava/lang/String;)V"}, at={@At(value="HEAD")}, cancellable=true)
    private void voxywhrv$loadAndroid(String tmpDir, CallbackInfo ci) {
        String path = WhrvNatives.path("librocksdbjni.so");
        if (path == null) {
            WhrvStatus.setNative("librocksdbjni.so", WhrvStatus.NativeState.FAILED);
            return;
        }
        try {
            System.load(path);
            WhrvStatus.setNative("librocksdbjni.so", WhrvStatus.NativeState.LOADED);
            WhrvEnv.LOGGER.info("Loaded Android native {}", path);
            ci.cancel();
        }
        catch (Throwable t) {
            WhrvStatus.setNative("librocksdbjni.so", WhrvStatus.NativeState.FAILED);
            WhrvEnv.LOGGER.error("Failed to load Android native {}", path, t);
        }
    }
}

