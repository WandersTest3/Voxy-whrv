package me.wanderstest3.voxywhrv;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.loader.api.FabricLoader;

public final class WhrvLogs {
    private static Path mgDir;
    private static Path target;

    private WhrvLogs() {
    }

    public static void init() {
        String env = System.getenv("MG_DIR_PATH");
        mgDir = Paths.get(env != null && !env.isEmpty() ? env : "/sdcard/MG", new String[0]);
        target = FabricLoader.getInstance().getGameDir().resolve("logs");
        WhrvEnv.LOGGER.info("MobileGlues folder: {}", mgDir);
        WhrvLogs.copy("whrv_crash.log", "mobileglues_crash.log");
        Thread hook = new Thread(WhrvLogs::copyLatest, "Voxy WHRV log copy");
        Runtime.getRuntime().addShutdownHook(hook);
    }

    public static void copyLatest() {
        WhrvLogs.copy("latest.log", "mobileglues_latest.log");
        WhrvLogs.copy("whrv_crash.log", "mobileglues_crash.log");
    }

    private static void copy(String name, String as) {
        if (mgDir == null) {
            return;
        }
        try {
            Path source = mgDir.resolve(name);
            if (Files.isRegularFile(source)) {
                Files.createDirectories(target);
                Files.copy(source, target.resolve(as), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Could not copy {} from {}", name, mgDir, t);
        }
    }
}

