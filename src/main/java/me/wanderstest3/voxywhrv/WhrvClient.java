package me.wanderstest3.voxywhrv;

import java.io.File;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import org.lwjgl.system.Configuration;

public final class WhrvClient
implements ClientModInitializer {
    public void onInitializeClient() {
        Path dir;
        if (!WhrvEnv.ANDROID) {
            WhrvEnv.LOGGER.info("Desktop platform detected, Voxy WHRV is idle");
            return;
        }
        WhrvEnv.LOGGER.info("Android detected (ABI {}), storage {}", WhrvEnv.ABI, WhrvStorage.describe());
        WhrvLogs.init();
        int geometryMB = WhrvConfig.geometryBufferMB();
        if (geometryMB > 0 && System.getProperty("voxy.geometryBufferSizeOverrideMB", "").isEmpty()) {
            System.setProperty("voxy.geometryBufferSizeOverrideMB", Integer.toString(geometryMB));
            WhrvEnv.LOGGER.info("Voxy geometry buffer limited to {} MB", geometryMB);
        }
        String zstd = WhrvNatives.path("liblwjgl_zstd.so");
        String lmdb = WhrvNatives.path("liblwjgl_lmdb.so");
        if (zstd == null || lmdb == null) {
            WhrvEnv.LOGGER.warn("LWJGL natives not ready (zstd={}, lmdb={})", zstd, lmdb);
        }
        if ((dir = WhrvNatives.abiDir()) != null) {
            String current = (String)Configuration.LIBRARY_PATH.get();
            String own = dir.toAbsolutePath().toString();
            if (current == null || current.isEmpty()) {
                Configuration.LIBRARY_PATH.set(own);
            } else if (!current.contains(own)) {
                Configuration.LIBRARY_PATH.set((own + File.pathSeparator + current));
            }
        }
    }
}

