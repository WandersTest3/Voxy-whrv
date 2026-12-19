package me.wanderstest3.voxywhrv.glsl;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvNatives;
import me.wanderstest3.voxywhrv.WhrvStatus;
import net.fabricmc.loader.api.FabricLoader;

public final class WhrvShaderTranslator {
    public static final int GL_VERTEX_SHADER = 35633;
    public static final int GL_FRAGMENT_SHADER = 35632;
    public static final int GL_COMPUTE_SHADER = 37305;
    public static final int GL_GEOMETRY_SHADER = 36313;
    private static final Map<String, String> CACHE = new ConcurrentHashMap<String, String>();
    private static final AtomicInteger DUMP_ID = new AtomicInteger();
    private static volatile int state;

    private WhrvShaderTranslator() {
    }

    private static boolean ready() {
        if (state == 0) {
            synchronized (WhrvShaderTranslator.class) {
                if (state == 0) {
                    state = 2;
                    String path = WhrvNatives.path("libwhrv_glsl.so");
                    if (path != null) {
                        try {
                            WhrvGlslNative.load(path);
                            WhrvStatus.setNative("libwhrv_glsl.so", WhrvStatus.NativeState.LOADED);
                            WhrvEnv.LOGGER.info("GLSL to GLSL ES translator loaded ({})", WhrvGlslNative.version());
                            state = 1;
                        } catch (Throwable t) {
                            WhrvStatus.setNative("libwhrv_glsl.so", WhrvStatus.NativeState.FAILED);
                            WhrvEnv.LOGGER.error("Failed to load GLSL translator {}", path, t);
                        }
                    } else {
                        WhrvStatus.setNative("libwhrv_glsl.so", WhrvStatus.NativeState.FAILED);
                    }
                }
            }
        }
        return state == 1;
    }

    private static int stage(int glType) {
        return switch (glType) {
            case 35633 -> 0;
            case 35632 -> 1;
            case 37305 -> 2;
            case 36313 -> 3;
            default -> -1;
        };
    }

    public static String process(int glType, String source) {
        String patched = WhrvShaderPatcher.patch(source, glType);
        int stage = WhrvShaderTranslator.stage(glType);
        if (stage < 0 || !WhrvShaderTranslator.ready()) {
            return patched;
        }
        String cached = CACHE.get(patched);
        if (cached != null) {
            return cached;
        }
        String[] error = new String[1];
        String essl = null;
        try {
            essl = WhrvGlslNative.translate(patched, stage, 320, error);
        }
        catch (Throwable t) {
            error[0] = t.toString();
        }
        if (essl == null) {
            WhrvStatus.shaderFailures.incrementAndGet();
            WhrvEnv.LOGGER.error("Shader translation failed, passing patched GLSL to the driver: {}", error[0]);
            WhrvShaderTranslator.dump("failed", patched, error[0]);
            return patched;
        }
        WhrvStatus.shaderTranslated.incrementAndGet();
        WhrvShaderTranslator.dump("ok", patched, essl);
        CACHE.put(patched, essl);
        return essl;
    }

    private static void dump(String kind, String input, String output) {
        if (!WhrvConfig.dumpShaders()) {
            return;
        }
        try {
            Path dir = FabricLoader.getInstance().getGameDir().resolve("voxywhrv-shaders");
            Files.createDirectories(dir);
            int id = DUMP_ID.incrementAndGet();
            Files.writeString(dir.resolve(id + "-" + kind + "-in.glsl"), input, StandardCharsets.UTF_8);
            Files.writeString(dir.resolve(id + "-" + kind + "-out.glsl"), (output == null ? "" : output), StandardCharsets.UTF_8);
        }
        catch (Exception exception) {

        }
    }
}

