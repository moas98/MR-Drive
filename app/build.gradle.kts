plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

base { archivesName.set("MR-Drive") }   // -> MR-Drive-release.apk

android {
    namespace = "com.mr.drive"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mr.drive"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("MR_KEYSTORE")
            val defaultKs = rootProject.file("mr-drive-release.jks")
            val ksFile = if (!ksPath.isNullOrEmpty() && file(ksPath).exists()) {
                file(ksPath)
            } else if (defaultKs.exists()) {
                defaultKs
            } else {
                null
            }
            if (ksFile != null) {
                storeFile = ksFile
                val storePassEnv = System.getenv("MR_STORE_PASS")
                storePassword = if (!storePassEnv.isNullOrEmpty()) storePassEnv else "000000"

                val keyAliasEnv = System.getenv("MR_KEY_ALIAS")
                keyAlias = if (!keyAliasEnv.isNullOrEmpty()) keyAliasEnv else "mr-drive"

                val keyPassEnv = System.getenv("MR_KEY_PASS")
                keyPassword = if (!keyPassEnv.isNullOrEmpty()) keyPassEnv else "000000"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/versions/9/OSGI-INF/MANIFEST.MF") }
    lint {
        disable.add("PackagedPrivateKey")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
