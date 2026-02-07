# Installing Dependencies for Local CI/CD Scripts

This guide will help you install the required dependencies: Java 17 and Android SDK.

---

## 📦 Required Dependencies

### 1. Java 17 (JDK)
- **Required by:** Build, test, and lint scripts
- **Version:** Eclipse Temurin 17 (recommended) or any Java 17 distribution
- **Download:** https://adoptium.net/temurin/releases/?version=17

### 2. Android SDK
- **Required by:** All scripts
- **Components:** SDK Platform 34, Build Tools
- **Best way:** Install Android Studio (includes SDK)

### 3. (Optional) Trivy
- **Required by:** Security script only
- **Auto-installs:** The script will offer to install it
- **Manual:** https://aquasecurity.github.io/trivy/

---

## 🚀 Installation Options

### Option 1: Automated Installation (Recommended)

**Requires Administrator Rights**

#### Step 1: Install Java 17

Open PowerShell as Administrator and run:

```powershell
# Install Eclipse Temurin 17 (Free, OpenJDK distribution)
choco install temurin17 -y

# OR install with Windows Package Manager (if available)
winget install EclipseAdoptium.Temurin.17.JDK
```

#### Step 2: Install Android Studio (includes SDK)

```powershell
# Install Android Studio
choco install androidstudio -y

# OR with winget
winget install Google.AndroidStudio
```

#### Step 3: Verify Installations

```powershell
# Check Java
java -version
# Should output: openjdk version "17.x.x"

# Check Android SDK
# After installing Android Studio, it will be in:
# C:\Users\YourUsername\AppData\Local\Android\Sdk
```

#### Step 4: Set Environment Variables

The installers should do this automatically, but if not:

1. Search for "Environment Variables" in Windows
2. Click "Edit the system environment variables"
3. Click "Environment Variables"
4. Add to `Path`:
   - `C:\Program Files\Eclipse Adoptium\jdk-17.x.x.x-hotspot\bin`
   - `%LOCALAPPDATA%\Android\Sdk\platform-tools`
   - `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest\bin`

---

### Option 2: Manual Installation

#### Step 1: Download and Install Java 17

1. Go to: https://adoptium.net/temurin/releases/?version=17
2. Download: **Windows x64 JDK .msi** package
3. Run the installer
4. Follow the prompts (use default settings)

#### Step 2: Download and Install Android Studio

1. Go to: https://developer.android.com/studio
2. Download: **Android Studio for Windows**
3. Run the installer
4. Follow the prompts (use default settings)
5. On first launch, Android Studio will download:
   - Android SDK Platform 34
   - Android Build Tools
   - Android SDK Platform-Tools

#### Step 3: Install Android SDK Command Line Tools

1. Open Android Studio
2. Go to: **Tools → SDK Manager**
3. Click **SDK Tools** tab
4. Check **Android SDK Command-line Tools (latest)**
5. Click **Apply** to install

#### Step 4: Set Environment Variables

1. Search for "Environment Variables" in Windows
2. Click "Edit the system environment variables"
3. Click "Environment Variables"
4. Under "User variables", edit `Path` and add:

```
C:\Program Files\Eclipse Adoptium\jdk-17.0.9.101-hotspot\bin
C:\Users\YourUsername\AppData\Local\Android\Sdk\platform-tools
C:\Users\YourUsername\AppData\Local\Android\Sdk\cmdline-tools\latest\bin
```

5. Click OK on all dialogs
6. **Restart your terminal/command prompt**

---

### Option 3: Portable Versions (No Admin Rights)

#### Java 17 (Portable)

1. Download JDK .zip from: https://adoptium.net/temurin/releases/?version=17
2. Extract to: `C:\Java\jdk-17`
3. Add to PATH: `C:\Java\jdk-17\bin`
4. Set `JAVA_HOME`: `C:\Java\jdk-17`

#### Android SDK (Command Line Only)

This is more complex without Android Studio. **Recommend using Option 2 with Android Studio.**

---

## ✅ Verification

After installation, verify everything works:

### Open a NEW terminal (important!) and run:

```powershell
# Check Java
java -version
# Expected: openjdk version "17.x.x"

# Check Java compiler
javac -version
# Expected: javac 17.x.x

# Check Android SDK
adb version
# Expected: Android Debug Bridge version x.x.x

# Check Gradle (from project)
cd C:\Users\plner\AndroidStudioProjects\gravityWell\GravityWell\simpleGame
.\gradlew.bat --version
# Expected: Gradle x.x.x with Java 17
```

---

## 🎯 Quick Test

After installing dependencies, test the build script:

```powershell
cd C:\Users\plner\AndroidStudioProjects\gravityWell\GravityWell\simpleGame
..\scripts\local-ci\build.ps1
```

Expected result:
- ✅ Java version detected
- ✅ Gradle wrapper found
- ✅ Build starts
- ✅ APK created

---

## 🔧 Troubleshooting

### Issue: "java is not recognized"

**Solution:**
1. Make sure you installed Java 17
2. Restart your terminal/command prompt
3. Check environment variables include Java bin directory
4. Run: `refreshenv` (if using PowerShell) or restart VS Code

### Issue: "gradlew.bat not found"

**Solution:**
```powershell
cd C:\Users\plner\AndroidStudioProjects\gravityWell\GravityWell\simpleGame
dir gradlew.bat
```

Should show the file exists.

### Issue: "Android SDK not found"

**Solution:**
1. Open Android Studio
2. Tools → SDK Manager
3. Make sure SDK location is set
4. Check `ANDROID_HOME` or `ANDROID_SDK_ROOT` environment variables

---

## 📋 Installation Summary

After completing the installation, you should have:

- ✅ Java 17 installed and in PATH
- ✅ Android SDK installed (via Android Studio)
- ✅ Environment variables set
- ✅ All scripts ready to run

---

## 🚀 Next Steps

Once dependencies are installed:

1. **Test the build script:**
   ```powershell
   .\scripts\local-ci\build.ps1
   ```

2. **Run the complete pipeline:**
   ```powershell
   .\scripts\local-ci\run-all.ps1
   ```

3. **Install pre-commit hook:**
   ```powershell
   .\scripts\local-ci\install-git-hooks.ps1
   ```

---

## 📞 Help

If you encounter issues:

1. Check [LOCAL_CI.md](LOCAL_CI.md) for troubleshooting
2. Review [TESTING_SUMMARY.md](TESTING_SUMMARY.md) for expected behavior
3. Check Android Studio setup: https://developer.android.com/studio/install

---

**Last Updated:** 2025-02-07
**Required For:** All local CI/CD scripts (except security, which needs Trivy)
