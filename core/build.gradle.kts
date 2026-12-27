plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.puch.autopunchapp.core"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)

    // OkHttp for network requests
    api("com.squareup.okhttp3:okhttp:4.12.0")

    // Hutool for date/time utilities
    api("cn.hutool:hutool-all:5.8.41")

    // BouncyCastle for SM2 encryption
    api("org.bouncycastle:bcprov-jdk18on:1.78.1")

    testImplementation(libs.junit)
}
