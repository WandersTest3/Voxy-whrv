package me.wanderstest3.voxywhrv;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WhrvNatives {
    public static final String ZSTD = "liblwjgl_zstd.so";
    public static final String LMDB = "liblwjgl_lmdb.so";
    public static final String ROCKSDB = "librocksdbjni.so";
    public static final String GLSL = "libwhrv_glsl.so";
    private static final Pattern APP_DATA = Pattern.compile("^(/data/(?:user/\\d+|user_de/\\d+|data)/[^/]+)(?:/|$)");
    private static final Map<String, Optional<Path>> EXTRACTED = new ConcurrentHashMap<String, Optional<Path>>();
    private static volatile Path abiDir;
    private static volatile boolean abiDirResolved;

    private WhrvNatives() {
    }

    private static String resource(String lib) {
        return "/natives/" + WhrvEnv.ABI + "/" + lib;
    }

    public static boolean has(String lib) {
        return WhrvEnv.ABI != null && WhrvNatives.class.getResource(WhrvNatives.resource(lib)) != null;
    }

    public static Path abiDir() {
        if (abiDirResolved) {
            return abiDir;
        }
        synchronized (WhrvNatives.class) {
            if (abiDirResolved) {
                return abiDir;
            }
            Path base = WhrvNatives.resolveBaseDir();
            abiDir = base == null || WhrvEnv.ABI == null ? null : base.resolve(WhrvEnv.ABI);
            abiDirResolved = true;
            if (abiDir == null) {
                WhrvEnv.LOGGER.error("No executable app-internal folder found for native extraction. Set nativesDir in config/voxy-whrv.properties");
            } else {
                WhrvEnv.LOGGER.info("Native folder: {}", abiDir);
            }
            return abiDir;
        }
    }

    public static String path(String lib) {
        return EXTRACTED.computeIfAbsent(lib, WhrvNatives::extract).map(p -> p.toAbsolutePath().toString()).orElse(null);
    }

    public static boolean loadWith(Consumer<String> load, String lib) {
        String path = WhrvNatives.path(lib);
        if (path == null) {
            WhrvStatus.setNative(lib, WhrvStatus.NativeState.FAILED);
            return false;
        }
        try {
            load.accept(path);
            WhrvStatus.setNative(lib, WhrvStatus.NativeState.LOADED);
            WhrvEnv.LOGGER.info("Loaded Android native {}", path);
            return true;
        }
        catch (Throwable t) {
            WhrvStatus.setNative(lib, WhrvStatus.NativeState.FAILED);
            WhrvEnv.LOGGER.error("Failed to load Android native {}", path, t);
            return false;
        }
    }

    private static Optional<Path> extract(String lib) {
        if (!WhrvNatives.has(lib)) {
            WhrvEnv.LOGGER.warn("No bundled {} for ABI {}", lib, WhrvEnv.ABI);
            return Optional.empty();
        }
        Path dir = WhrvNatives.abiDir();
        if (dir == null) {
            return Optional.empty();
        }
        try (InputStream in = WhrvNatives.class.getResourceAsStream(WhrvNatives.resource(lib));){
            byte[] data = in.readAllBytes();
            Path target = dir.resolve(lib);
            if (Files.isRegularFile(target) && Files.size(target) == (long)data.length && Arrays.equals(WhrvNatives.sha256(Files.readAllBytes(target)), WhrvNatives.sha256(data))) {
                Optional<Path> optional2 = Optional.of(target);
                return optional2;
            }
            Files.createDirectories(dir);
            Path tmp = Files.createTempFile(dir, lib, ".tmp");
            Files.write(tmp, data);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (Exception e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            File f = target.toFile();
            f.setReadable(true, false);
            f.setExecutable(true, false);
            WhrvEnv.LOGGER.info("Extracted {} ({} bytes)", target, data.length);
            Optional<Path> optional = Optional.of(target);
            return optional;
        }
        catch (Exception e) {
            WhrvEnv.LOGGER.error("Failed to extract {}", lib, e);
            return Optional.empty();
        }
    }

    private static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    private static Path resolveBaseDir() {
        String value;
        LinkedHashSet<Path> candidates = new LinkedHashSet<Path>();
        String custom = WhrvConfig.nativesDir();
        if (!custom.isEmpty()) {
            candidates.add(Path.of(custom, new String[0]));
        }
        ArrayList<String> sources = new ArrayList<String>();
        for (String key : new String[]{"java.library.path", "sun.boot.library.path", "java.home", "java.io.tmpdir", "user.home", "user.dir"}) {
            value = System.getProperty(key);
            if (value == null) continue;
            sources.add(value);
        }
        for (String key : new String[]{"HOME", "TMPDIR", "POJAV_NATIVEDIR", "LD_LIBRARY_PATH"}) {
            value = System.getenv(key);
            if (value == null) continue;
            sources.add(value);
        }
        for (String source : sources) {
            for (String part : source.split(Pattern.quote(File.pathSeparator))) {
                Matcher m = APP_DATA.matcher(part.trim());
                if (!m.find()) continue;
                candidates.add(Path.of(m.group(1), "cache", "voxywhrv"));
            }
        }
        String tmp = System.getProperty("java.io.tmpdir");
        if (tmp != null && tmp.startsWith("/data/")) {
            candidates.add(Path.of(tmp, "voxywhrv"));
        }
        for (Path candidate : candidates) {
            if (!WhrvNatives.writable(candidate)) continue;
            return candidate;
        }
        return null;
    }

    private static boolean writable(Path dir) {
        try {
            Files.createDirectories(dir);
            Path probe = Files.createTempFile(dir, "probe", ".tmp");
            Files.deleteIfExists(probe);
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }
}

