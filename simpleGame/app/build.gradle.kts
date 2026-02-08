import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.gravitywell.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gravitywell.game"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Game-specific configs
        multiDexEnabled = true
    }

    signingConfigs {
        create("release") {
            // For development: use debug keystore (NEVER ship this)
            // For production: configure environment variables or keystore.properties
            storeFile = file(getKeystorePath())
            storePassword = getKeystoreProperty("storePassword")
            keyAlias = getKeystoreProperty("keyAlias")
            keyPassword = getKeystoreProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true

            // Use R8 full mode for maximum optimization
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            // Sign with release keystore
            signingConfig = signingConfigs.getByName("release")

            // Disable strict mode for production
            manifestPlaceholders["enableStrictMode"] = "false"

            // Enable optimization
            isJniDebuggable = false
            isRenderscriptDebuggable = false
            renderscriptOptimLevel = 3
        }

        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true

            // Enable strict mode for development
            manifestPlaceholders["enableStrictMode"] = "true"
        }

        create("benchmark") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("standard") {
            dimension = "distribution"
            // Regular Google Play release
        }
        create("amazon") {
            dimension = "distribution"
            applicationIdSuffix = ".amazon"
            // Amazon Appstore release
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi"
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/LICENSE.md"
            excludes += "/META-INF/LICENSE-notice.md"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    // Jacoco for test coverage
    jacoco {
        version = "0.8.12"
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose BOM
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.hilt.common)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // Collections - Immutable
    implementation(libs.kotlinx.collections.immutable)

    // Testing - Unit
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.arch.core.testing)
    testImplementation(libs.truth)
    testImplementation(libs.kotlin.test)

    // Testing - UI
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Testing - Mocking for Android Tests
    androidTestImplementation(libs.mockk)
    androidTestImplementation(libs.kotlinx.coroutines.test)

    // Hilt Testing
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)

    // Room Testing
    testImplementation(libs.room.testing)
}

// Allow JUnit 5 tests
tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

// JaCoCo coverage configuration
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testStandardDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    val fileFilter = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "android/**/*.*",
        "**/dagger/**",
        "**/hilt_aggregate/**",
        "**/Hilt_/**",
        "**/di/**",
        "**/generated/**"
    )

    val debugTree = fileTree("${buildDir}/tmp/kotlin-classes/standardDebug") {
        exclude(fileFilter)
    }

    val mainSrc = "${project.projectDir}/src/main/java"
    val kotlinSrc = "${project.projectDir}/src/main/kotlin"

    sourceDirectories.setFrom(files(listOf(mainSrc, kotlinSrc)))
    classDirectories.setFrom(files(listOf(debugTree)))
    executionData.setFrom(fileTree(buildDir) {
        include("jacoco/testStandardDebugUnitTest.exec")
    })
}

// Coverage verification
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("jacocoTestReport")

    violationRules {
        rule {
            limit {
                minimum = "0.80".toBigDecimal() // 80% minimum coverage
            }
        }

        // Domain layer should have 95%+
        rule {
            element = "CLASS"
            includes = listOf("com.gravitywell.game.domain.**")

            limit {
                minimum = "0.95".toBigDecimal()
            }
        }
    }
}

// Check coverage after tests
tasks.named("check") {
    dependsOn("jacocoTestCoverageVerification")
}

/**
 * Helper functions for keystore configuration.
 *
 * IMPORTANT: Never commit real keystore passwords to version control.
 * Use one of these secure methods:
 *
 * 1. Environment variables (CI/CD):
 *    export KEYSTORE_PATH=/path/to/keystore.jks
 *    export KEYSTORE_PASSWORD=your_password
 *    export KEY_ALIAS=your_alias
 *    export KEY_PASSWORD=your_key_password
 *
 * 2. keystore.properties file (local development):
 *    Create keystore.properties in project root (gitignored):
 *    storeFile=/path/to/keystore.jks
 *    storePassword=your_password
 *    keyAlias=your_alias
 *    keyPassword=your_key_password
 *
 * 3. Android Studio signing configuration:
 *    Build → Generate Signed Bundle/APK → Create new keystore
 */

fun getKeystorePath(): String {
    // Try environment variable first (CI/CD)
    System.getenv("KEYSTORE_PATH")?.let { return it }

    // Try keystore.properties file (local development)
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    if (keystorePropertiesFile.exists()) {
        val properties = Properties()
        keystorePropertiesFile.inputStream().use { properties.load(it) }
        properties.getProperty("storeFile")?.let { return it }
    }

    // Fallback to debug keystore for development
    return "${System.getProperty("user.home")}/.android/debug.keystore"
}

fun getKeystoreProperty(propertyName: String): String {
    // Try environment variable first
    val envVarName = when (propertyName) {
        "storePassword" -> "KEYSTORE_PASSWORD"
        "keyAlias" -> "KEY_ALIAS"
        "keyPassword" -> "KEY_PASSWORD"
        else -> propertyName
    }
    System.getenv(envVarName)?.let { return it }

    // Try keystore.properties file
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    if (keystorePropertiesFile.exists()) {
        val properties = Properties()
        keystorePropertiesFile.inputStream().use { properties.load(it) }
        properties.getProperty(propertyName)?.let { return it }
    }

    // Fallback to debug keystore defaults
    return when (propertyName) {
        "storePassword" -> "android"
        "keyAlias" -> "androiddebugkey"
        "keyPassword" -> "android"
        else -> ""
    }
}

/**
 * Version Management
 *
 * Update versionCode and versionName for each release:
 *
 * Format: MAJOR.MINOR.PATCH (e.g., 1.0.0)
 * - MAJOR: Breaking changes, new features
 * - MINOR: New features, backward compatible
 * - PATCH: Bug fixes, small improvements
 *
 * versionCode: Increment by 1 for each release (must be monotonic)
 * - 1 = 1.0.0
 * - 2 = 1.0.1
 * - 3 = 1.1.0
 * - 4 = 2.0.0
 */
