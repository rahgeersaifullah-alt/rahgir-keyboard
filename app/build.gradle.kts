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
        versionCode = 12
        versionName = "2.10"
    }
    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            applicationIdSuffix = ".direct"
            buildConfigField("boolean", "PLAY_STORE_DISTRIBUTION", "false")
        }
        create("playStore") {
            dimension = "distribution"
            buildConfigField("boolean", "PLAY_STORE_DISTRIBUTION", "true")
        }
    }
    buildFeatures { buildConfig = true }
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
        getByName("release") {
            val storePath = System.getenv("KEYSTORE_FILE")
            val storePass = System.getenv("KEYSTORE_PASS")
            val alias = System.getenv("KEY_ALIAS")
            val keyPass = System.getenv("KEY_PASSWORD")
            if (!storePath.isNullOrBlank() && !storePass.isNullOrBlank() && !alias.isNullOrBlank() && !keyPass.isNullOrBlank()) {
                signingConfig = signingConfigs.create("releaseUpload") {
                    storeFile = file(storePath)
                    storePassword = storePass
                    keyAlias = alias
                    keyPassword = keyPass
                }
            }
            isMinifyEnabled = false
        }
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
