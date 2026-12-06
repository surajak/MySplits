plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
    // alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.SohamProject.mysplits"
    compileSdk = 35

    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                ?: providers.gradleProperty("MYAPP_UPLOAD_STORE_PASSWORD").orNull
                ?: error("Missing RELEASE_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                ?: providers.gradleProperty("MYAPP_UPLOAD_KEY_ALIAS").orNull
                ?: error("Missing RELEASE_KEY_ALIAS")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                ?: providers.gradleProperty("MYAPP_UPLOAD_KEY_PASSWORD").orNull
                ?: error("Missing RELEASE_KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "com.SohamProject.mysplits"
        minSdk = 24
        targetSdk = 35
        versionCode = 12
        versionName = "1.12"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")


    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.gson)
    // Import the Firebase BoM (it manages versions for all Firebase libs)
    implementation(platform("com.google.firebase:firebase-bom:32.8.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")
    implementation("com.google.zxing:core:3.5.3")
}

afterEvaluate {
    tasks.named("assembleDebug") {
        doLast {
            val apkFile = File("$buildDir/outputs/apk/debug/app-debug.apk")
            val versionName = android.defaultConfig.versionName ?: "0.0"
            val newName = "MySplits_v${versionName}.apk"
            val newFile = File("$buildDir/outputs/apk/debug/$newName")
            if (apkFile.exists()) {
                apkFile.renameTo(newFile)
                println("APK renamed to: $newName")
            }
        }
    }

    tasks.named("assembleRelease") {
        doLast {
            val apkFile = File("$buildDir/outputs/apk/release/app-release.apk")
            val versionName = android.defaultConfig.versionName ?: "0.0"
            val newName = "MySplits_v${versionName}.apk"
            val newFile = File("$buildDir/outputs/apk/release/$newName")
            if (apkFile.exists()) {
                apkFile.renameTo(newFile)
                println("APK renamed to: $newName")
            }
        }
    }
}


