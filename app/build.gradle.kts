plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "ru.naks.trainer"
 compileSdk = 35
 buildFeatures { buildConfig = true }
 val releaseStore = System.getenv("NAKS_KEYSTORE_PATH")
 if (!releaseStore.isNullOrBlank()) {
  signingConfigs.create("naksRelease") {
   storeFile = file(releaseStore)
   storePassword = System.getenv("NAKS_STORE_PASSWORD")
   keyAlias = System.getenv("NAKS_KEY_ALIAS")
   keyPassword = System.getenv("NAKS_KEY_PASSWORD")
  }
  buildTypes.getByName("release").signingConfig = signingConfigs.getByName("naksRelease")
 }
 defaultConfig { applicationId = "ru.naks.trainer"; minSdk = 24; targetSdk = 34; versionCode = 4; versionName = "0.1.3" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.core:core:1.13.1"); testImplementation("junit:junit:4.13.2"); testImplementation("org.json:json:20240303") }
