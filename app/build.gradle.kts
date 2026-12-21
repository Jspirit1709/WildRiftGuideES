plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.riftwise.app"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.riftwise.app"
    minSdk = 26
    targetSdk = 36
    versionCode = providers.gradleProperty("versionCode").orNull?.toIntOrNull() ?: 11
    versionName = providers.gradleProperty("versionName").orNull ?: "1.3.5"
  }

  signingConfigs {
    val customDebugKs = file("${rootDir}/debug.keystore")
    if (customDebugKs.exists()) {
      create("debugConfig") {
        storeFile = customDebugKs
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
    val ksPath = System.getenv("RIFTWISE_KEYSTORE_PATH")
    if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
      create("release") {
        storeFile = file(ksPath)
        storePassword = System.getenv("RIFTWISE_KEYSTORE_PASSWORD") ?: ""
        keyAlias = System.getenv("RIFTWISE_KEY_ALIAS") ?: ""
        keyPassword = System.getenv("RIFTWISE_KEY_PASSWORD") ?: ""
      }
    }
  }

  buildTypes {
    debug {
      signingConfigs.findByName("debugConfig")?.let { signingConfig = it }
    }
    release {
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfigs.findByName("release")?.let { signingConfig = it }
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { test ->
        test.maxHeapSize = "2048m"
        test.testLogging {
          exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
          showCauses = true
          showStackTraces = true
        }
        test.systemProperty(
          "robolectric.dependency.repo.url",
          providers.systemProperty("robolectric.dependency.repo.url").orNull
            ?: "https://maven-central.storage-download.googleapis.com/maven2",
        )
        test.systemProperty(
          "robolectric.dependency.repo.id",
          providers.systemProperty("robolectric.dependency.repo.id").orNull ?: "central",
        )
      }
    }
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.coil.compose)
  implementation(libs.okhttp)
  implementation(libs.moshi.kotlin)
  ksp(libs.moshi.kotlin.codegen)
  implementation(libs.kotlinx.coroutines.android)

  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.junit)
  testImplementation(libs.org.json)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.kotlinx.coroutines.test)
}
