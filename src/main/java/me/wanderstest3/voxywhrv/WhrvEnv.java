package me.wanderstest3.voxywhrv;

import java.io.File;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WhrvEnv {
    public static final String MOD_ID = "voxywhrv";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"Voxy WHRV");
    public static final boolean ANDROID;
    public static final String ABI;

    private WhrvEnv() {
    }

    private static boolean detectAndroid() {
        boolean bionic;
        if (System.getenv("ANDROID_ROOT") != null || System.getenv("ANDROID_DATA") != null || System.getenv("ANDROID_ART_ROOT") != null) {
            return true;
        }
        if (System.getProperty("java.home", "").matches("^/data/(?:user/\\d+|data)/.*")) {
            return true;
        }
        boolean bl = bionic = new File("/system/lib64/libc.so").exists() || new File("/system/lib/libc.so").exists();
        if (!bionic) {
            return false;
        }
        for (String key : new String[]{"POJAV_RENDERER", "POJAV_NATIVEDIR", "FCL_NATIVEDIR", "MG_DIR_PATH", "LIBGL_ES"}) {
            if (System.getenv(key) == null) continue;
            return true;
        }
        String libPath = System.getProperty("java.library.path", "");
        return new File("/system/build.prop").isFile() || libPath.contains("/data/app/") || libPath.contains("/data/user/") || new File("/apex").isDirectory();
    }

    private static String resolveAbi(String arch) {
        return switch (arch.toLowerCase(Locale.ROOT)) {
            case "aarch64", "arm64" -> "arm64-v8a";
            case "arm", "armv7", "armv7l", "armv8l", "armeabi-v7a" -> "armeabi-v7a";
            case "x86_64", "amd64" -> "x86_64";
            case "x86", "i386", "i486", "i586", "i686" -> "x86";
            default -> null;
        };
    }

    static {
        String force = System.getProperty("voxywhrv.force");
        ANDROID = force != null ? Boolean.parseBoolean(force) : WhrvEnv.detectAndroid();
        ABI = WhrvEnv.resolveAbi(System.getProperty("os.arch", ""));
    }
}

