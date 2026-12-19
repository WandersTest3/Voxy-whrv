package me.wanderstest3.voxywhrv;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class WhrvStatus {
    private static final Map<String, NativeState> NATIVES = new ConcurrentHashMap<String, NativeState>();
    public static volatile String glVendor = "";
    public static volatile String glRenderer = "";
    public static volatile String glVersion = "";
    public static volatile int glPatched;
    public static volatile boolean compute;
    public static volatile boolean indirectCount;
    public static volatile boolean voxyChecked;
    public static volatile boolean voxyAvailable;
    public static volatile boolean glesMode;
    public static volatile boolean mgFork;
    public static final AtomicInteger shaderTranslated;
    public static final AtomicInteger shaderFailures;
    public static volatile int lastDrawCount;
    public static volatile long maxStorageBlock;
    public static volatile long indirectCalls;
    public static volatile long indirectSkipped;
    public static volatile long indirectDraws;
    public static volatile boolean bufferStorage;
    public static volatile boolean persistentMapping;
    public static volatile boolean dsaWorking;

    private WhrvStatus() {
    }

    public static void setNative(String lib, NativeState state) {
        NATIVES.put(lib, state);
    }

    public static NativeState getNative(String lib) {
        NativeState state = NATIVES.get(lib);
        if (state != null) {
            return state;
        }
        return WhrvNatives.has(lib) ? NativeState.PENDING : NativeState.MISSING;
    }

    static {
        shaderTranslated = new AtomicInteger();
        shaderFailures = new AtomicInteger();
        bufferStorage = true;
        persistentMapping = true;
        dsaWorking = true;
    }

    public static enum NativeState {
        PENDING,
        LOADED,
        FAILED,
        MISSING;

    }
}

