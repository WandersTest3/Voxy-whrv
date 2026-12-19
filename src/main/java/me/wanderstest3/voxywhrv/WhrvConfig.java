package me.wanderstest3.voxywhrv;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class WhrvConfig {
    private static final String FILE_NAME = "voxy-whrv.properties";
    private static StorageBackend storageBackend = StorageBackend.AUTO;
    private static String nativesDir = "";
    private static boolean indirectCountBridge = true;
    private static Mode glesCompat = Mode.AUTO;
    private static int geometryBufferMB = 256;
    private static int modelAtlasRows = 64;
    private static boolean debugProbe;
    private static Mode terrainStencil;
    private static final int CONFIG_VERSION = 3;
    private static boolean dumpShaders;
    private static Mode cullFallback;
    private static Mode depthNearest;
    private static Mode ssaoMode;
    private static boolean debugNoDiscard;
    private static Mode depthSampler = Mode.AUTO;
    private static Mode quadFix = Mode.AUTO;
    private static Mode ssaoResolve = Mode.AUTO;
    private static Mode gpuIndirect = Mode.AUTO;
    private static boolean loaded;

    private WhrvConfig() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);){
                props.load(reader);
            }
            catch (Exception e) {
                WhrvEnv.LOGGER.warn("Failed to read {}, using defaults", file, e);
            }
        }
        try {
            storageBackend = StorageBackend.valueOf(props.getProperty("storageBackend", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            storageBackend = StorageBackend.AUTO;
        }
        nativesDir = props.getProperty("nativesDir", "").trim();
        indirectCountBridge = Boolean.parseBoolean(props.getProperty("indirectCountBridge", "true").trim());
        try {
            glesCompat = Mode.valueOf(props.getProperty("glesCompat", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            glesCompat = Mode.AUTO;
        }
        try {
            geometryBufferMB = Integer.parseInt(props.getProperty("geometryBufferMB", "256").trim());
            modelAtlasRows = WhrvConfig.parseInt(props, "modelAtlasRows", 64, 8, 256);
        }
        catch (NumberFormatException e) {
            geometryBufferMB = 256;
        }
        dumpShaders = Boolean.parseBoolean(props.getProperty("dumpShaders", "false").trim());
        try {
            cullFallback = Mode.valueOf(props.getProperty("cullFallback", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            cullFallback = Mode.AUTO;
        }
        try {
            depthNearest = Mode.valueOf(props.getProperty("depthNearest", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            depthNearest = Mode.AUTO;
        }
        try {
            ssaoMode = Mode.valueOf(props.getProperty("ssao", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            ssaoMode = Mode.AUTO;
        }
        int version = 0;
        try {
            version = Integer.parseInt(props.getProperty("configVersion", "0").trim());
        }
        catch (NumberFormatException numberFormatException) {

        }
        if (version < 2 && geometryBufferMB == 1024) {
            geometryBufferMB = 256;
        }
        debugProbe = version < 3 || Boolean.parseBoolean(props.getProperty("debugProbe", "true").trim());
        try {
            terrainStencil = Mode.valueOf(props.getProperty("terrainStencil", "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            terrainStencil = Mode.AUTO;
        }
        debugNoDiscard = Boolean.parseBoolean(props.getProperty("debugNoDiscard", "false").trim());
        depthSampler = WhrvConfig.parseMode(props, "depthSampler");
        quadFix = WhrvConfig.parseMode(props, "quadFix");
        ssaoResolve = WhrvConfig.parseMode(props, "ssaoResolve");
        gpuIndirect = WhrvConfig.parseMode(props, "gpuIndirect");
        props.setProperty("storageBackend", storageBackend.name());
        props.setProperty("nativesDir", nativesDir);
        props.setProperty("indirectCountBridge", Boolean.toString(indirectCountBridge));
        props.setProperty("glesCompat", glesCompat.name());
        props.setProperty("geometryBufferMB", Integer.toString(geometryBufferMB));
        props.setProperty("modelAtlasRows", Integer.toString(modelAtlasRows));
        props.setProperty("dumpShaders", Boolean.toString(dumpShaders));
        props.setProperty("cullFallback", cullFallback.name());
        props.setProperty("depthNearest", depthNearest.name());
        props.setProperty("ssao", ssaoMode.name());
        props.setProperty("debugNoDiscard", Boolean.toString(debugNoDiscard));
        props.setProperty("depthSampler", depthSampler.name());
        props.setProperty("quadFix", quadFix.name());
        props.setProperty("ssaoResolve", ssaoResolve.name());
        props.setProperty("gpuIndirect", gpuIndirect.name());
        props.setProperty("debugProbe", Boolean.toString(debugProbe));
        props.setProperty("terrainStencil", terrainStencil.name());
        props.setProperty("configVersion", Integer.toString(3));
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);){
                props.store(writer, "Voxy WHRV - storageBackend: AUTO, ROCKSDB, LMDB | nativesDir: custom extraction folder (app-internal storage) | indirectCountBridge: true, false | glesCompat: AUTO, ON, OFF | geometryBufferMB: 0 keeps Voxy default | dumpShaders: true, false | cullFallback: AUTO, ON, OFF | depthNearest: AUTO, ON, OFF | ssao: AUTO, ON, OFF | debugNoDiscard: true, false | debugProbe: true, false | terrainStencil: AUTO, ON, OFF");
            }
        }
        catch (Exception e) {
            WhrvEnv.LOGGER.warn("Failed to write {}", file, e);
        }
    }

    public static StorageBackend storageBackend() {
        WhrvConfig.load();
        return storageBackend;
    }

    public static String nativesDir() {
        WhrvConfig.load();
        return nativesDir;
    }

    public static Mode glesCompat() {
        WhrvConfig.load();
        return glesCompat;
    }

    public static int geometryBufferMB() {
        WhrvConfig.load();
        return geometryBufferMB;
    }

    public static boolean dumpShaders() {
        WhrvConfig.load();
        return dumpShaders;
    }

    public static boolean indirectCountBridge() {
        WhrvConfig.load();
        return indirectCountBridge;
    }

    public static Mode cullFallback() {
        WhrvConfig.load();
        return cullFallback;
    }

    public static boolean depthNearest() {
        WhrvConfig.load();
        return switch (depthNearest) {
            case ON -> true;
            case OFF -> false;
            case AUTO -> WhrvStatus.glesMode;
        };
    }

    private static Mode parseMode(Properties props, String key) {
        try {
            return Mode.valueOf(props.getProperty(key, "AUTO").trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            return Mode.AUTO;
        }
    }

    private static int parseInt(Properties props, String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(props.getProperty(key, Integer.toString(fallback)).trim())));
        }
        catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int modelAtlasRows() {
        WhrvConfig.load();
        return modelAtlasRows;
    }

    public static boolean depthSamplerEnabled() {
        WhrvConfig.load();
        return depthSampler != Mode.OFF;
    }

    public static boolean quadFixEnabled() {
        WhrvConfig.load();
        return quadFix != Mode.OFF;
    }

    public static boolean gpuIndirectEnabled() {
        WhrvConfig.load();
        return gpuIndirect != Mode.OFF;
    }

    public static boolean ssaoResolveEnabled() {
        WhrvConfig.load();
        return ssaoResolve != Mode.OFF;
    }

    public static Mode ssaoMode() {
        WhrvConfig.load();
        return ssaoMode;
    }

    public static boolean debugNoDiscard() {
        WhrvConfig.load();
        return debugNoDiscard;
    }

    public static boolean debugProbe() {
        WhrvConfig.load();
        return debugProbe;
    }

    public static boolean terrainStencilOff() {
        WhrvConfig.load();
        return switch (terrainStencil) {
            case ON -> false;
            case OFF -> true;
            case AUTO -> WhrvStatus.glesMode;
        };
    }

    static {
        terrainStencil = Mode.AUTO;
        cullFallback = Mode.AUTO;
        depthNearest = Mode.AUTO;
        ssaoMode = Mode.AUTO;
    }

    public static enum StorageBackend {
        AUTO,
        ROCKSDB,
        LMDB;

    }

    public static enum Mode {
        AUTO,
        ON,
        OFF;

    }
}

