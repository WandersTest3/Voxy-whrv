package me.wanderstest3.voxywhrv.mixin;

import java.util.List;
import java.util.Set;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvNatives;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class WhrvMixinPlugin
implements IMixinConfigPlugin {
    public void onLoad(String mixinPackage) {
        WhrvEnv.LOGGER.info("Platform: {} | os.arch={} | ABI={}", WhrvEnv.ANDROID ? "Android" : "Desktop", System.getProperty("os.arch"), WhrvEnv.ABI);
    }

    public String getRefMapperConfig() {
        return null;
    }

    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String name;
        if (!WhrvEnv.ANDROID) {
            return false;
        }
        return switch (name = mixinClassName.substring(mixinClassName.lastIndexOf(46) + 1)) {
            case "LibZstdMixin" -> WhrvNatives.has("liblwjgl_zstd.so");
            case "LibLMDBMixin" -> WhrvNatives.has("liblwjgl_lmdb.so");
            case "NativeLibraryLoaderMixin" -> WhrvNatives.has("librocksdbjni.so");
            case "CapabilitiesMixin", "MDICSectionRendererMixin" -> WhrvConfig.indirectCountBridge();
            default -> true;
        };
    }

    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    public List<String> getMixins() {
        return null;
    }

    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

