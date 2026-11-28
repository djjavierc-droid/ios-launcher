plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.ioslauncher.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ioslauncher.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Firma FIJA: el keystore vive en GitHub Secrets (IOS_KEYSTORE_B64 +
    // IOS_KEYSTORE_PASSWORD + IOS_KEY_ALIAS + IOS_KEY_PASSWORD) y el
    // workflow lo vuelca a $IOS_KEYSTORE_FILE. Misma clave en cada build:
    // las actualizaciones instalan encima. Si las variables no están
    // (build local sin secretos), el release se firma con la clave debug
    // para que el build no falle; CI siempre usa la fija.
    signingConfigs {
        create("fixed") {
            val f = System.getenv("IOS_KEYSTORE_FILE")
            if (!f.isNullOrBlank()) {
                storeFile = file(f)
                storePassword = System.getenv("IOS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("IOS_KEY_ALIAS")
                keyPassword = System.getenv("IOS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Con keystore fijo -> firma fija; sin él -> firma debug.
            signingConfig = if (System.getenv("IOS_KEYSTORE_FILE").isNullOrBlank()) {
                signingConfigs.getByName("debug")
            } else {
                signingConfigs.getByName("fixed")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.fragment.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose)
    implementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(libs.junit)
}
