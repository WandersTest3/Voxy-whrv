#!/usr/bin/env bash
set -euo pipefail
NDK=${NDK:-$HOME/android-ndk-r28c}
TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
API=21
L=${SRC:-$HOME/src}/lwjgl3/modules/lwjgl
OUT=${OUT_ROOT:-$PWD}/natives
VS=${SRC:-$HOME/src}/lwjgl3/config/linux/version.script

declare -A TRIPLE=( [arm64-v8a]=aarch64-linux-android [armeabi-v7a]=armv7a-linux-androideabi [x86_64]=x86_64-linux-android [x86]=i686-linux-android )
declare -A LARCH=( [arm64-v8a]=arm64 [armeabi-v7a]=arm32 [x86_64]=x64 [x86]=x86 )

for ABI in arm64-v8a armeabi-v7a x86_64 x86; do
  CC="$TC/${TRIPLE[$ABI]}${API}-clang"
  W=${OUT_ROOT:-$PWD}/obj/$ABI
  mkdir -p $W/zstd $W/lmdb $OUT/$ABI
  COMMON="-c -std=gnu11 -O3 -fPIC -pthread -DNDEBUG -DLWJGL_LINUX -DLWJGL_${LARCH[$ABI]} -U_FORTIFY_SOURCE -D_FORTIFY_SOURCE=0 -D_GNU_SOURCE -D_FILE_OFFSET_BITS=64 -fvisibility=hidden -ffunction-sections -fdata-sections -w -I${JDK_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}/include -I${JDK_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}/include/linux -I$L/core/src/main/c -I$L/core/src/main/c/linux"
  if [ "$ABI" = "armeabi-v7a" ]; then COMMON="$COMMON -mfpu=neon -mfloat-abi=softfp"; fi

  ZSRC=$L/zstd/src/main/c
  ZFILES=$(ls $ZSRC/common/*.c $ZSRC/compress/*.c $ZSRC/decompress/*.c $ZSRC/dictBuilder/*.c $L/xxhash/src/main/c/xxhash.c $L/zstd/src/generated/c/*.c)
  ZEXTRA=""
  if [ "$ABI" = "x86_64" ]; then ZFILES="$ZFILES $(ls $ZSRC/decompress/*.S)"; else ZEXTRA="-DZSTD_DISABLE_ASM"; fi
  for f in $ZFILES; do
    o=$W/zstd/$(basename $f).o
    FX=""; case "$f" in *cover.c) FX="-U_GNU_SOURCE";; esac
    $CC $COMMON $FX $ZEXTRA -DZSTD_MULTITHREAD -I$ZSRC -I$ZSRC/common -I$L/xxhash/src/main/c "$f" -o "$o" &
    while [ "$(jobs -r | wc -l)" -ge 3 ]; do wait -n; done
  done
  wait
  $CC -shared -O3 -fPIC -pthread -z noexecstack -Wl,-z,max-page-size=16384 -Wl,--gc-sections -Wl,--no-undefined -Wl,--version-script,$VS -o $OUT/$ABI/liblwjgl_zstd.so $W/zstd/*.o
  $TC/llvm-strip --strip-unneeded $OUT/$ABI/liblwjgl_zstd.so

  MSRC=$L/lmdb/src/main/c
  for f in $MSRC/mdb.c $MSRC/midl.c $L/lmdb/src/generated/c/*.c; do
    $CC $COMMON -DMDB_USE_ROBUST=0 -I$MSRC "$f" -o $W/lmdb/$(basename $f).o &
  done
  wait
  $CC -shared -O3 -fPIC -pthread -z noexecstack -Wl,-z,max-page-size=16384 -Wl,--gc-sections -Wl,--no-undefined -Wl,--version-script,$VS -o $OUT/$ABI/liblwjgl_lmdb.so $W/lmdb/*.o
  $TC/llvm-strip --strip-unneeded $OUT/$ABI/liblwjgl_lmdb.so
  echo "OK $ABI"
done
