plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.workoutwidget"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.workoutwidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "8.0"
    }

    // Постоянный ключ подписи: следующие версии ставятся поверх старой без удаления.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
