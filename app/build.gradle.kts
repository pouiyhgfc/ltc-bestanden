plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "nl.ltc.bestanden"
    compileSdk = 37

    defaultConfig {
        applicationId = "nl.ltc.bestanden"
        minSdk = 33
        targetSdk = 36
        // -Pcode en -Pnaam alleen voor de proef met updates (hulp/update_proef.py)
        versionCode = providers.gradleProperty("code").orNull?.toInt() ?: 20
        versionName = providers.gradleProperty("naam").orNull ?: "0.2"
        // hier kijkt de app naar updates; bij de proef is dat de computer zelf, zonder https
        val proefbron = providers.gradleProperty("updates").orNull
        manifestPlaceholders += mapOf("updates" to (proefbron ?: "https://github.com/pouiyhgfc/ltc-bestanden/releases/"), "zonderSlot" to (proefbron != null).toString())
    }

    // De echte sleutel staat niet in de repo. Zonder sleutel bouw je een testversie met de standaardsleutel van Android Studio;
    // die kan niet over een officiële versie heen worden gezet.
    val sleutel = System.getenv("LTC_SLEUTEL")?.let { rootProject.file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (sleutel != null) create("ltc") {
            storeFile = sleutel
            storePassword = System.getenv("LTC_SLEUTEL_WACHTWOORD")
            keyAlias = "ltc"
            keyPassword = System.getenv("LTC_SLEUTEL_WACHTWOORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (sleutel != null) "ltc" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

composeCompiler {
    // de gegevens uit de kern veranderen nooit van binnen: zo tekent Compose alleen rijen opnieuw die echt anders zijn
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("app/stabiel.conf"))
}

dependencies {
    implementation(project(":kern"))
    implementation(project(":updates"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coil.compose)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui.compose)
    implementation(libs.kotlinx.coroutines.android)
}
