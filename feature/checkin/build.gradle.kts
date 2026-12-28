plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.puch.autopunchapp.feature.checkin"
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

    lint {
        abortOnError = false
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // OkHttp for network requests
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation(libs.junit)
}
