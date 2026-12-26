plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.rahgir.keyboard"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.rahgir.keyboard"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "2.9"
    }
    signingConfigs {
        create("rahgir") {
            val kp = System.getenv("KEYSTORE_PASS")
            val kf = file("rahgir.p12")
            if (!kp.isNullOrEmpty() && kf.exists()) {
                storeFile = kf; storePassword = kp; keyAlias = "rahgir"; keyPassword = kp; storeType = "PKCS12"
            }
        }
    }
    buildTypes {
        getByName("debug") {
            val kp = System.getenv("KEYSTORE_PASS")
            if (!kp.isNullOrEmpty() && file("rahgir.p12").exists()) signingConfig = signingConfigs.getByName("rahgir")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
