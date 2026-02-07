# Local ARM64 Build Investigation Summary

**Date**: 2026-02-07

## Findings

After extensive investigation, **local Android building on Termux/ARM64 is not viable** due to fundamental architectural differences.

## What Was Tried

### 1. Termux AAPT2 Package
```bash
apt install aapt2
```
- **Status**: Installed (version 2.19)
- **Issue**: Incompatible with Android Gradle Plugin 8.7.3 resource linking
- **Error**: `failed to load include path android.jar`

### 2. ARM64 Prebuilt Binaries

#### lzhiyong/android-sdk-tools
- **Downloaded**: aarch64 build tools
- **Issue**: Built for Android OS (Bionic libc), not Linux
- **Binary type**: `ELF executable, 64-bit LSB arm64, static, for Android 30`

#### AndroidIDEOfficial/platform-tools
- **Version**: v34.0.4
- **Issue**: Built for Android OS, not Linux
- **Binary type**: `ELF executable, 64-bit LSB arm64, static, for Android 34`

#### rendiix/termux-aapt
- **Version**: termux-sdk-tools-34.0.0
- **Issue**: Built for Android OS, not Linux
- **Binary type**: `ELF shared object, 64-bit LSB arm64, dynamic (/system/bin/linker64), for Android 32`

### 3. Build From Source Attempt
- Attempted to install build dependencies (ninja, meson, clang, cmake)
- **Complexity**: Building AAPT2 from source requires:
  - Android NDK
  - Full AOSP source tree sync
  - Complex build configuration
  - Estimated time: 4-8 hours

## The Core Problem

| Platform | What We Have | What We Need |
|----------|--------------|--------------|
| **Termux** | Linux ARM64 (musl/libc) | - |
| **Available binaries** | Android OS ARM64 (Bionic) | ❌ Incompatible |
| **Official tools** | Linux x86-64 only | ❌ Wrong architecture |

## Technical Details

**Why binaries don't work:**
- Android OS uses **Bionic libc** (`/system/bin/linker64`)
- Termux uses **Linux libc** (musl or glibc via dynamic linker)
- They are **binary incompatible**

**Why Gradle fails:**
```
ERROR: AAPT: error: failed to load include path /path/to/android.jar
```
The Termux AAPT2 doesn't properly support the include path syntax used by AGP 8.7.3.

## Viable Solutions

### Option 1: Cloud CI/CD (RECOMMENDED) ✅
- **GitHub Actions**: Already configured in `.github/workflows/ci.yml`
- **Cost**: Free for public repositories
- **Setup**: Just push code to GitHub

### Option 2: Remote Build Machine
- Any x86-64 Linux, macOS, or Windows machine
- Use `gradlew assembleDebug`
- Transfer APK back to device

### Option 3: Cloud VM
- AWS, GCP, Azure free tier
- Set up build environment
- SSH in to build

### Option 4: Code Spaces
- GitHub Codespaces (ARM64 supported)
- VS Code in browser
- Full build environment

## Sources

- [lzhiyong/android-sdk-tools](https://github.com/lzhiyong/android-sdk-tools) - ARM64 Android SDK tools
- [AndroidIDEOfficial/platform-tools](https://github.com/AndroidIDEOfficial/platform-tools/releases) - Platform tools v34.0.4
- [rendiix/termux-aapt](https://github.com/rendiix/termux-aapt) - Termux aapt/aapt2
- [SnowNF/ndk-aarch64-linux](https://github.com/SnowNF/ndk-aarch64-linux) - NDK for ARM64 Linux
- [Stack Overflow: ARM64 AAPT2](https://stackoverflow.com/questions/79271391/is-it-possible-to-obtain-the-aapt2-binary-file-built-for-the-arm64-architecture)
- [Arch Linux ARM android-tools](https://archlinuxarm.org/packages/aarch64/android-tools)

## Recommendation

**Use GitHub Actions for building**. The repository already has CI/CD configured. Push the code and download the built APK from the Actions tab.

## Local Development

For development on Termux:
- ✅ Edit source code
- ✅ Run Git commands
- ✅ Write tests
- ❌ Build APK (use GitHub Actions)
