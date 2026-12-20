plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.eduardo.freio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eduardo.freio"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Chave fixa: assim cada build novo instala POR CIMA do anterior (sem perder seus dados).
    // É um app pessoal, então tudo bem a chave ficar no repositório.
    signingConfigs {
        getByName("debug") {
            storeFile = file("freio-debug.keystore")
            storePassword = "android"
            keyAlias = "freio"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Sem dependências externas: só o SDK do Android.
