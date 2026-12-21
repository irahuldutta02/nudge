import java.util.Properties

plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.plugin.compose")
}

val version = Properties().apply { file("../version.properties").inputStream().use { load(it) } }

// Release signing: keystore.properties at the repo root (gitignored) or NUDGE_KEYSTORE* variables.
val signing = Properties().apply {
  val f = rootProject.file("../keystore.properties")
  if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(prop: String, env: String): String? = signing.getProperty(prop) ?: System.getenv(env)

android {
  namespace = "com.irahuldutta02.nudge"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.irahuldutta02.nudge"
    minSdk = 35
    targetSdk = 35
    versionCode = version.getProperty("versionCode").toInt()
    versionName = version.getProperty("versionName")
  }

  signingConfigs {
    create("release") {
      val store = signingValue("storeFile", "NUDGE_KEYSTORE")
      if (store != null) {
        storeFile = if (store.startsWith("/")) file(store) else rootProject.file("../$store")
        storePassword = signingValue("storePassword", "NUDGE_KEYSTORE_PASSWORD")
        keyAlias = signingValue("keyAlias", "NUDGE_KEY_ALIAS")
        keyPassword = signingValue("keyPassword", "NUDGE_KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  lint {
    abortOnError = false
  }
}

dependencies {
  val bom = platform("androidx.compose:compose-bom:2026.09.00")
  implementation(bom)
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.foundation:foundation")
  implementation("androidx.compose.material3:material3")
  implementation("androidx.compose.material:material-icons-extended:1.7.8")
  implementation("androidx.activity:activity-compose:1.13.1")
  implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
  implementation("androidx.core:core-ktx:1.20.0")
  debugImplementation("androidx.compose.ui:ui-tooling")

  testImplementation("junit:junit:4.13.2")
  testImplementation("org.json:json:20250517")
}
