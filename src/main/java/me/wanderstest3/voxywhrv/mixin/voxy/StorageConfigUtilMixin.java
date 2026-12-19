package me.wanderstest3.voxywhrv.mixin.voxy;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.cortex.voxy.common.StorageConfigUtil;
import me.cortex.voxy.common.config.section.SectionSerializationStorage;
import me.cortex.voxy.common.config.storage.StorageConfig;
import me.cortex.voxy.common.config.storage.lmdb.LMDBStorageBackend;
import me.cortex.voxy.common.config.storage.other.CompressionStorageAdaptor;
import me.cortex.voxy.common.config.storage.rocksdb.RocksDBStorageBackend;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value={StorageConfigUtil.class})
public abstract class StorageConfigUtilMixin {
    @ModifyReturnValue(method={"createDefaultSerializer"}, at={@At(value="RETURN")})
    private static SectionSerializationStorage.Config voxywhrv$androidBackend(SectionSerializationStorage.Config config) {
        StorageConfig storageConfig;
        if (WhrvStorage.useLmdb() && (storageConfig = config.storage) instanceof CompressionStorageAdaptor.Config) {
            CompressionStorageAdaptor.Config compression = (CompressionStorageAdaptor.Config)storageConfig;
            if (compression.delegate instanceof RocksDBStorageBackend.Config) {
                compression.delegate = new LMDBStorageBackend.Config();
                WhrvEnv.LOGGER.info("New Voxy world storage: LMDB + ZSTD");
            }
        }
        return config;
    }
}

