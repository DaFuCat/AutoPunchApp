plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.puch.autopunchapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.puch.autopunchapp"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    // OkHttp for network requests
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Hutool for date/time utilities
    implementation("cn.hutool:hutool-all:5.8.41")

    // BouncyCastle for SM2 encryption
    implementation("org.bouncycastle:bcprov-jdk18on:1.78.1")
}
