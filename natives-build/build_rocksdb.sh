#!/usr/bin/env bash
set -euo pipefail
ABI=$1
NDK=${NDK:-$HOME/android-ndk-r28c}
TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
API=24
R=${SRC:-$HOME/src}/rocksdb
Z=${SRC:-$HOME/src}/lwjgl3/modules/lwjgl/zstd/src/main/c
W=${OUT_ROOT:-$PWD}/rdb/$ABI
OUT=${OUT_ROOT:-$PWD}/natives/$ABI
JOBS=${JOBS:-2}
declare -A TRIPLE=( [arm64-v8a]=aarch64-linux-android [armeabi-v7a]=armv7a-linux-androideabi [x86_64]=x86_64-linux-android [x86]=i686-linux-android )
CC="$TC/${TRIPLE[$ABI]}${API}-clang"
CXX="$TC/${TRIPLE[$ABI]}${API}-clang++"
mkdir -p $W/zstd/obj $W/zstd/include $OUT

if [ ! -f $W/zstd/libzstd.a ]; then
  ZEXTRA="-DZSTD_DISABLE_ASM"
  ZFILES=$(ls $Z/common/*.c $Z/compress/*.c $Z/decompress/*.c $Z/dictBuilder/*.c ${SRC:-$HOME/src}/lwjgl3/modules/lwjgl/xxhash/src/main/c/xxhash.c)
  if [ "$ABI" = "x86_64" ]; then ZEXTRA=""; ZFILES="$ZFILES $(ls $Z/decompress/*.S)"; fi
  for f in $ZFILES; do
    $CC -c -O3 -fPIC -DNDEBUG -DZSTD_MULTITHREAD $ZEXTRA -fvisibility=hidden -ffunction-sections -fdata-sections -w -I$Z -I$Z/common -I${SRC:-$HOME/src}/lwjgl3/modules/lwjgl/xxhash/src/main/c "$f" -o $W/zstd/obj/$(basename $f).o &
    while [ "$(jobs -r | wc -l)" -ge $JOBS ]; do wait -n; done
  done
  wait
  $TC/llvm-ar rcs $W/zstd/libzstd.a $W/zstd/obj/*.o
  cp $Z/zstd.h $Z/zstd_errors.h $Z/zdict.h $W/zstd/include/
fi

if [ ! -f $W/build/librocksdb.a ]; then
  cmake -S $R -B $W/build -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake \
    -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-$API -DANDROID_STL=c++_static \
    -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON \
    -DCMAKE_C_FLAGS="-ffunction-sections -fdata-sections" -DCMAKE_CXX_FLAGS="-ffunction-sections -fdata-sections -Wno-error" \
    -DPORTABLE=1 -DFAIL_ON_WARNINGS=OFF -DUSE_RTTI=1 \
    -DWITH_ZSTD=ON -DZSTD_INCLUDE_DIRS=$W/zstd/include -DZSTD_LIBRARIES=$W/zstd/libzstd.a \
    -DWITH_SNAPPY=OFF -DWITH_LZ4=OFF -DWITH_ZLIB=OFF -DWITH_BZ2=OFF -DWITH_GFLAGS=OFF -DWITH_JEMALLOC=OFF -DWITH_LIBURING=OFF -DWITH_TBB=OFF -DWITH_NUMA=OFF \
    -DWITH_TESTS=OFF -DWITH_ALL_TESTS=OFF -DWITH_BENCHMARK_TOOLS=OFF -DWITH_TOOLS=OFF -DWITH_CORE_TOOLS=OFF -DWITH_TRACE_TOOLS=OFF -DWITH_EXAMPLES=OFF \
    -DROCKSDB_BUILD_SHARED=OFF -DWITH_JNI=OFF -DCMAKE_FIND_ROOT_PATH=$W/zstd > $W/cmake.log 2>&1
  ninja -C $W/build -j$JOBS rocksdb > $W/ninja.log 2>&1
fi

grep -m1 "^  DEFINES" $W/build/build.ninja | sed 's/^  DEFINES = //' > $W/defines.txt
mkdir -p $W/jni
for f in $(cat ${OUT_ROOT:-$PWD}/jni_sources.txt); do
  case "$f" in *native_comparator_wrapper_test.cc|*rocksdb_exception_test.cc|*testable_event_listener.cc|*write_batch_test.cc) continue;; esac
  o=$W/jni/$(echo $f | tr '/' '_').o
  [ -f $o ] && continue
  $CXX -c -std=c++20 -O2 -fPIC -DNDEBUG $(cat $W/defines.txt) -ffunction-sections -fdata-sections -w \
    -I${JDK_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}/include -I${JDK_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}/include/linux -I$R -I$R/include -I$R/java -I$R/java/include -I$W/zstd/include "$R/java/$f" -o "$o" &
  while [ "$(jobs -r | wc -l)" -ge $JOBS ]; do wait -n; done
done
wait
$CXX -shared -fPIC -static-libstdc++ -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,max-page-size=16384 -Wl,--exclude-libs,ALL \
  -o $OUT/librocksdbjni.so $W/jni/*.o $W/build/librocksdb.a $W/zstd/libzstd.a -llog -lm -ldl
$TC/llvm-strip --strip-unneeded $OUT/librocksdbjni.so
echo "OK $ABI"
