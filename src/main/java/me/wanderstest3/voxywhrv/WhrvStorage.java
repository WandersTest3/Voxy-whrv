package me.wanderstest3.voxywhrv;

public final class WhrvStorage {
    private WhrvStorage() {
    }

    public static boolean useLmdb() {
        return switch (WhrvConfig.storageBackend()) {
            case LMDB -> true;
            case ROCKSDB -> false;
            case AUTO -> !WhrvNatives.has("librocksdbjni.so");
        };
    }

    public static String describe() {
        return WhrvStorage.useLmdb() ? "LMDB + ZSTD" : "RocksDB + ZSTD";
    }
}

