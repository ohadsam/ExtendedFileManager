import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    id("jacoco")
}

android {
    namespace = "com.efm.filemanager"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.efm.filemanager"
        minSdk = 26
        targetSdk = 35
        versionCode = 81
        versionName = "0.32.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing comes from the Actions secrets (.github/workflows/release.yml). Without them the release
    // build stays unsigned, so a CI check build can never be installed or published by mistake.
    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_FILE")
            if (keystorePath != null) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (System.getenv("KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            enableUnitTestCoverage = true
        }
    }

    // Phase 20: report generation only, no enforced threshold yet -- there's no way to run
    // Gradle in this sandbox to see real current coverage numbers first, and picking a
    // threshold blind risks failing CI on every push until it's guessed right. A follow-up
    // slice adds `testCoverage.minimumCoverage`/a verification task once real numbers exist.
    testCoverage {
        jacocoVersion = "0.8.12"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs +=
            listOf(
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
                "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            )
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.coil.compose)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.transformer)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.junrar)
    implementation(libs.timber)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.uiautomator)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    source.setFrom(files("src/main/java", "src/test/java", "src/androidTest/java"))
}

// EXPLORATORY: there's no way to run the full Android Gradle build in this sandbox (dl.google.com
// is network-blocked) to see real class-output paths or a real current coverage number before
// picking a threshold. This task exists only to print what AGP's own createDebugUnitTestCoverageReport
// run actually produced, read once from a CI log, so the real paths below can be confirmed or
// corrected in a follow-up commit rather than guessed blind. Not wired into check/build; CI runs it
// as its own explicit step. Remove once jacocoTestCoverageVerification below is confirmed working.
tasks.register("jacocoDiagnostics") {
    dependsOn("testDebugUnitTest")
    doLast {
        val buildDir = layout.buildDirectory.get().asFile
        val execFiles = fileTree(buildDir) { include("**/*.exec", "**/*.ec") }
        println("JACOCO_DIAGNOSTICS exec files: " + execFiles.files.map { it.relativeTo(buildDir).path })
        listOf(
            "intermediates/javac/debug/classes",
            "intermediates/javac/debugUnitTest/classes",
            "tmp/kotlin-classes/debug",
            "tmp/kotlin-classes/debugUnitTest",
            "kotlin/compileDebugKotlin/classes",
            "kotlin/compileDebugUnitTestKotlin/classes",
        ).forEach { rel ->
            val dir = buildDir.resolve(rel)
            val fileCount = if (dir.exists()) dir.walkTopDown().count { it.isFile } else 0
            println("JACOCO_DIAGNOSTICS candidate $rel exists=${dir.exists()} fileCount=$fileCount")
        }
    }
}

// Same exploratory caveat as jacocoDiagnostics above: classDirectories/executionData are a
// best guess pending confirmation from a real CI run (see docs/PLAN.md Phase 20), not yet wired
// into check/build. minimum is deliberately set high (not a real target) so its own failure
// message reports the actual observed coverage ratio, read once to pick a real threshold.
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("testDebugUnitTest")
    val buildDir = layout.buildDirectory.get().asFile
    val coverageExcludes =
        listOf(
            "**/R.class",
            "**/R$*.class",
            "**/BuildConfig.*",
            "**/Manifest*.*",
            "**/*_Factory.*",
            "**/*_MembersInjector.*",
            "**/Hilt_*.*",
            "**/*_HiltModules*.*",
            "**/dagger/hilt/**",
            "**/di/**",
        )
    classDirectories.setFrom(
        fileTree(buildDir.resolve("intermediates/javac/debug/classes")) { exclude(coverageExcludes) },
        fileTree(buildDir.resolve("tmp/kotlin-classes/debug")) { exclude(coverageExcludes) },
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(buildDir) { include("**/*.exec", "**/*.ec") })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.99".toBigDecimal()
            }
        }
    }
}
