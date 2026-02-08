# Windows File Lock Issue - Test Execution

## Problem

Unit tests cannot run because Gradle cannot delete the `output.bin` file in the test results directory. This occurs when:

1. **Android Studio is running** - holds file locks on build/test outputs
2. **Previous test run didn't complete cleanly** - leaves file handles open
3. **Windows file locking behavior** - more aggressive than Unix systems

## Error Message

```
java.io.IOException: Unable to delete directory
'simpleGame\app\build\test-results\testStandardDebugUnitTest\binary'
Failed to delete some children. This might happen because a process has files open
- output.bin
```

## Solutions

### Solution 1: Close Android Studio (RECOMMENDED)

**Steps:**
1. Close Android Studio completely
2. Wait 5 seconds
3. Run tests from command line

```powershell
# From PowerShell
cd C:\Users\plner\AndroidStudioProjects\gravityWell\GravityWell\simpleGame
./gradlew.bat testStandardDebugUnitTest --no-daemon
```

### Solution 2: Run Tests from Android Studio

**Why this works:** Android Studio manages file locks internally when running tests through its UI.

**Steps:**
1. Open Android Studio
2. Open the project
3. Right-click on `simpleGame` module
4. Select "Run Tests" or use Ctrl+Shift+F10

### Solution 3: Use close_studio.ps1 Script

**If you have this script**, it will:
1. Gracefully close Android Studio
2. Wait for process termination
3. Kill Java processes if needed
4. Allow you to run tests

```powershell
.\close_studio.ps1
cd simpleGame
./gradlew.bat testStandardDebugUnitTest --no-daemon
```

### Solution 4: Modify Gradle Configuration (Advanced)

Add to `simpleGame/app/build.gradle.kts` to disable binary output:

```kotlin
tasks.withType<Test> {
    // Disable binary output (may affect some IDE integrations)
    systemProperty("junit.platform.listeners.uid.uniqueids", "false")
}
```

**Note:** This may affect test report generation in some tools.

### Solution 5: Clean Build First

```powershell
# Stop Gradle daemon
cd simpleGame
./gradlew.bat --stop

# Kill all Java processes
..\kill_java.ps1

# Wait
Start-Sleep -Seconds 5

# Clear build
robocopy C:\temp_empty app\build /MIR /R:1 /W:1

# Run tests immediately
./gradlew.bat testStandardDebugUnitTest --no-daemon
```

## Why This Happens

1. **Gradle Design:** Gradle tries to delete test output directories before running tests
2. **Windows Locking:** Windows prevents deletion of open files
3. **Android Studio:** Keeps files open for code analysis, indexing, etc.
4. **Test Runner:** JUnit 5 platform uses binary output for test results

## Workaround for CI/CD

In CI/CD environments (GitHub Actions, Jenkins), this issue doesn't occur because:
- No IDE is running
- Clean environment each build
- No file locks from previous runs

Your local scripts will work fine in CI/CD.

## Current Status

- ✅ Build works
- ✅ Lint works
- ⚠️ Tests blocked by file lock (Windows + Android Studio issue)

## Recommendation

**For local development:**
- Run tests from Android Studio's UI (avoid command-line file locks)

**For CI/CD:**
- Your scripts will work perfectly in clean environments

**Alternative:**
- Close Android Studio when running full CI from command line
