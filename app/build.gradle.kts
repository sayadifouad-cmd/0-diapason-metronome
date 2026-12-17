// Configuration du module « app » : c'est lui qui produit l'APK.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.fouad.diapason"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.fouad.diapason"
        minSdk = 26          // Android 8.0 et plus récent
        targetSdk = 35       // Android 15
        versionCode = 1
        versionName = "0.1"
    }

    buildTypes {
        release {
            // Pas de réduction de code pour ce projet d'apprentissage :
            // le code produit reste facile à inspecter.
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

// Aucune dépendance externe : seulement Android et Kotlin.
// Pas de Compose, pas d'AndroidX, donc un APK très léger.
dependencies {
}
