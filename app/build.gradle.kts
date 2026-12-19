import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Version : la CI pose NOTES_VERSION_CODE (100 + numéro de run, croissant) et NOTES_VERSION_NAME (« 1.0.<run> ») ;
// en local, 1 et « 1.0.dev ». Signature : la clé de release vient de l'environnement (secrets GitHub, ou signing.env
// hors dépôt en local) ; sans elle, la clé de débogage (une APK de débogage ne met jamais à jour l'APK publiée).
val vCode = (System.getenv("NOTES_VERSION_CODE") ?: "1").toInt()
val vName = System.getenv("NOTES_VERSION_NAME") ?: "1.0.dev"
val ksPath = System.getenv("NOTES_KEYSTORE")
val hasRelease = !ksPath.isNullOrBlank() && File(ksPath).isFile

android {
    namespace = "fr.hadrienrose.notes"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.hadrienrose.notes"
        minSdk = 29
        targetSdk = 35
        versionCode = vCode
        versionName = vName
        buildConfigField("String", "SITE", "\"https://notes.hadrien-rose.com\"")
        buildConfigField("String", "UPDATE_JSON", "\"https://github.com/hadrien-rose/notes-android/releases/latest/download/version.json\"")
    }

    signingConfigs {
        if (hasRelease) {
            create("release") {
                storeFile = File(ksPath!!)
                storePassword = System.getenv("NOTES_KEYSTORE_PASS")
                keyAlias = System.getenv("NOTES_KEY_ALIAS") ?: "notes"
                keyPassword = System.getenv("NOTES_KEY_PASS")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isDebuggable = false
            signingConfig = if (hasRelease) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = false }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
