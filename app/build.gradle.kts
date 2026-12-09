import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.FileInputStream
import java.util.Properties
import kotlin.apply

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.hilt.android)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.lamz"
  compileSdk {
    version = release(37) {
      minorApiLevel = 2
    }
  }

  defaultConfig {
    applicationId = "com.pengingatsholat.krmzpq"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }


  // Helper to resolve external local keystore dynamically from C:/development/keystore/keystore.properties
  // without hardcoding credentials. Also handles legacy storeFile paths by checking beside keystore.properties.
  val externalPropsFile = file("C:/development/keystore/keystore.properties")
  val localKeystoreProps: Properties? = if (externalPropsFile.exists()) {
    Properties().apply { FileInputStream(externalPropsFile).use { load(it) } }
  } else {
    null
  }
  val resolvedLocalStoreFile = localKeystoreProps?.let { props ->
    val configuredPath = props.getProperty("storeFile")?.takeIf { it.isNotBlank() }
    val candidates = listOfNotNull(
      configuredPath?.let { file(it) },
      configuredPath?.let { File(externalPropsFile.parentFile, File(it).name) },
      File(externalPropsFile.parentFile, "lamz-keystore"),
    )
    candidates.firstOrNull { it.exists() } ?: candidates.first()
  }
  val hasValidLocalKeystore = localKeystoreProps != null &&
          resolvedLocalStoreFile != null &&
          resolvedLocalStoreFile.exists() &&
          !localKeystoreProps.getProperty("storePassword").isNullOrBlank() &&
          !localKeystoreProps.getProperty("keyAlias").isNullOrBlank() &&
          !localKeystoreProps.getProperty("keyPassword").isNullOrBlank()

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      val projectDebugKeystore = file("${rootDir}/debug.keystore")
      if (projectDebugKeystore.exists()) {
        storeFile = projectDebugKeystore
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      } else if (hasValidLocalKeystore) {
        storeFile = resolvedLocalStoreFile
        storePassword = localKeystoreProps.getProperty("storePassword")
        keyAlias = localKeystoreProps.getProperty("keyAlias")
        keyPassword = localKeystoreProps.getProperty("keyPassword")
      } else {
        val defaultDebug = signingConfigs.getByName("debug")
        storeFile = defaultDebug.storeFile
        storePassword = defaultDebug.storePassword
        keyAlias = defaultDebug.keyAlias
        keyPassword = defaultDebug.keyPassword
      }
    }
    // External release signing configuration reading dynamically from C:/development/keystore/keystore.properties
    // without hardcoding credentials. Kept separate so AI Studio's default `release` & `debugConfig` remain intact.
    create("localRelease") {
      val useLocalKeystore = project.findProperty("useLocalKeystore")?.toString()?.toBoolean() == true
      if (localKeystoreProps != null && resolvedLocalStoreFile != null) {
        if (useLocalKeystore && !resolvedLocalStoreFile.exists()) {
          throw GradleException("Keystore file tidak ditemukan di: ${resolvedLocalStoreFile.absolutePath}")
        }
        storeFile = resolvedLocalStoreFile
        storePassword = localKeystoreProps.getProperty("storePassword")
          ?: if (useLocalKeystore) throw GradleException("Properti 'storePassword' tidak ditemukan di keystore.properties") else ""
        keyAlias = localKeystoreProps.getProperty("keyAlias")
          ?: if (useLocalKeystore) throw GradleException("Properti 'keyAlias' tidak ditemukan di keystore.properties") else ""
        keyPassword = localKeystoreProps.getProperty("keyPassword")
          ?: if (useLocalKeystore) throw GradleException("Properti 'keyPassword' tidak ditemukan di keystore.properties") else ""
      } else if (useLocalKeystore) {
        throw GradleException(
          "File konfigurasi signing tidak ditemukan di: ${externalPropsFile.absolutePath}. " +
                  "Buat file keystore.properties dengan kunci storeFile, storePassword, keyAlias, dan keyPassword."
        )
      }
    }
  }

  androidResources {
    localeFilters += listOf("id", "en")
  }

  flavorDimensions += "environment"

  productFlavors {
    create("dev") {
      dimension = "environment"
      applicationIdSuffix = ".dev"
      versionNameSuffix = "-dev"
      resValue("string", "app_name", "Pengingat Sholat Dev")
      buildConfigField("String", "BUILD_ENV", "\"DEV\"")
      buildConfigField("String", "BASE_URL", "\"https://equran.id/api/v2/\"")
    }
    create("qa") {
      dimension = "environment"
      applicationIdSuffix = ".qa"
      versionNameSuffix = "-qa"
      resValue("string", "app_name", "Pengingat Sholat QA")
      buildConfigField("String", "BUILD_ENV", "\"QA\"")
      buildConfigField("String", "BASE_URL", "\"https://equran.id/api/v2/\"")
    }
    create("prod") {
      dimension = "environment"
      resValue("string", "app_name", "Pengingat Sholat")
      buildConfigField("String", "BUILD_ENV", "\"RELEASE\"")
      buildConfigField("String", "BASE_URL", "\"https://equran.id/api/v2/\"")
    }
  }

  buildTypes {
    release {
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val aiStudioReleaseKeystore = file(System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks")
      signingConfig = if (aiStudioReleaseKeystore.exists()) {
        signingConfigs.getByName("release")
      } else if (hasValidLocalKeystore) {
        signingConfigs.getByName("localRelease")
      } else {
        signingConfigs.getByName("release")
      }
    }
    debug {
      isDebuggable = true
      isMinifyEnabled = false
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

dependencies {
  coreLibraryDesugaring(libs.desugar.jdk.libs)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.hilt.android)
  implementation(libs.androidx.hilt.work)
  implementation(libs.androidx.hilt.navigation.compose)
  implementation(libs.converter.kotlinx.serialization)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.okhttp)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.hilt.compiler)
  "ksp"(libs.androidx.hilt.compiler)
  "ksp"(libs.kotlin.metadata.jvm)
  annotationProcessor(libs.kotlin.metadata.jvm)
}

configurations.configureEach {
  resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:${libs.versions.kotlin.get()}")
}
