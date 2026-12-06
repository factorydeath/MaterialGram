#!/usr/bin/env bash
# Сборка libtgwsproxy.so для arm64-v8a и armeabi-v7a и копирование в app/src/main/jniLibs.
# Нужны: rustup (цели aarch64-linux-android, armv7-linux-androideabi) и Android NDK.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/.android-sdk}}"
NDK="${ANDROID_NDK_HOME:-$(ls -d "$SDK"/ndk/* | sort -V | tail -1)}"
BIN="$(ls -d "$NDK"/toolchains/llvm/prebuilt/*/bin)"
# 16 КБ выравнивание сегментов: требование Google Play для Android 15+.
PAGE="-C link-arg=-Wl,-z,max-page-size=16384 --remap-path-prefix=$HOME/.cargo=CARGO_HOME"

export CC_aarch64_linux_android="$BIN/aarch64-linux-android24-clang"
export AR_aarch64_linux_android="$BIN/llvm-ar"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$BIN/aarch64-linux-android24-clang"
export CC_armv7_linux_androideabi="$BIN/armv7a-linux-androideabi24-clang"
export AR_armv7_linux_androideabi="$BIN/llvm-ar"
export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER="$BIN/armv7a-linux-androideabi24-clang"
export RUSTFLAGS="$PAGE"

OUT="../app/src/main/jniLibs"
mkdir -p "$OUT/arm64-v8a" "$OUT/armeabi-v7a"
cargo build --release --target aarch64-linux-android
cp target/aarch64-linux-android/release/libtgwsproxy.so "$OUT/arm64-v8a/"
cargo build --release --target armv7-linux-androideabi
cp target/armv7-linux-androideabi/release/libtgwsproxy.so "$OUT/armeabi-v7a/"
