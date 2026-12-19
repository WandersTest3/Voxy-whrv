#!/usr/bin/env bash
set -euo pipefail
ABI=$1
NDK=${NDK:-$HOME/android-ndk-r28c}
SRC=${SRC:-$HOME/src}
OUT_ROOT=${OUT_ROOT:-$PWD}
JDK_HOME=${JDK_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}
JOBS=${JOBS:-2}
API=24
HERE=$(cd "$(dirname "$0")" && pwd)
W=$OUT_ROOT/glslbuild/$ABI
mkdir -p $W
if [ "$ABI" = "host" ]; then
  TC=()
  CXX=g++
  OUT=$OUT_ROOT/natives/host
else
  TC=(-DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-$API -DANDROID_STL=c++_static)
  declare -A TRIPLE=( [arm64-v8a]=aarch64-linux-android [armeabi-v7a]=armv7a-linux-androideabi [x86_64]=x86_64-linux-android [x86]=i686-linux-android )
  CXX="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/${TRIPLE[$ABI]}${API}-clang++"
  OUT=$OUT_ROOT/natives/$ABI
fi
mkdir -p $OUT
COMMON=(-G Ninja -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON "-DCMAKE_CXX_FLAGS=-ffunction-sections -fdata-sections -fvisibility=hidden -fvisibility-inlines-hidden" "-DCMAKE_C_FLAGS=-ffunction-sections -fdata-sections -fvisibility=hidden")
if [ ! -f $W/glslang/glslang/libglslang.a ]; then
  cmake -S $SRC/glslang -B $W/glslang "${COMMON[@]}" "${TC[@]}" -DENABLE_OPT=OFF -DENABLE_HLSL=OFF -DENABLE_GLSLANG_BINARIES=OFF -DGLSLANG_TESTS=OFF -DBUILD_TESTING=OFF -DBUILD_SHARED_LIBS=OFF -DGLSLANG_ENABLE_INSTALL=OFF -DENABLE_SPVREMAPPER=OFF > $W/glslang.cmake.log 2>&1
  ninja -C $W/glslang -j$JOBS glslang SPIRV glslang-default-resource-limits > $W/glslang.ninja.log 2>&1
fi
if [ ! -f $W/spvc/libspirv-cross-glsl.a ]; then
  cmake -S $SRC/SPIRV-Cross -B $W/spvc "${COMMON[@]}" "${TC[@]}" -DSPIRV_CROSS_CLI=OFF -DSPIRV_CROSS_ENABLE_TESTS=OFF -DSPIRV_CROSS_SHARED=OFF -DSPIRV_CROSS_STATIC=ON -DSPIRV_CROSS_ENABLE_HLSL=OFF -DSPIRV_CROSS_ENABLE_MSL=OFF -DSPIRV_CROSS_ENABLE_CPP=OFF -DSPIRV_CROSS_ENABLE_REFLECT=OFF -DSPIRV_CROSS_ENABLE_C_API=OFF -DSPIRV_CROSS_ENABLE_UTIL=OFF > $W/spvc.cmake.log 2>&1
  ninja -C $W/spvc -j$JOBS spirv-cross-glsl spirv-cross-core > $W/spvc.ninja.log 2>&1
fi
LIBS=$(find $W/glslang -name "*.a" | sort | tr '\n' ' ')
EXTRA=()
if [ "$ABI" = "host" ]; then EXTRA=(-static-libstdc++ -static-libgcc); else EXTRA=(-static-libstdc++ -Wl,-z,max-page-size=16384 -llog); fi
$CXX -shared -fPIC -O2 -std=c++17 -fexceptions -ffunction-sections -fdata-sections -fvisibility=hidden \
  -I$JDK_HOME/include -I$JDK_HOME/include/linux -I$SRC/glslang -I$W/glslang/include -I$SRC/SPIRV-Cross \
  $HERE/glsl/whrv_glsl.cpp -o $OUT/libwhrv_glsl.so \
  -Wl,--start-group $LIBS $W/spvc/libspirv-cross-glsl.a $W/spvc/libspirv-cross-core.a -Wl,--end-group \
  -Wl,--gc-sections -Wl,--no-undefined -Wl,--exclude-libs,ALL "${EXTRA[@]}"
if [ "$ABI" != "host" ]; then $NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip --strip-unneeded $OUT/libwhrv_glsl.so; else strip --strip-unneeded $OUT/libwhrv_glsl.so; fi
echo "OK $ABI $(stat -c%s $OUT/libwhrv_glsl.so)"
