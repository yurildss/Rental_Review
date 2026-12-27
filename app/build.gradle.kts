import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)

    // Add the Google services Gradle plugin
    id("com.google.gms.google-services")
    id("kotlin-kapt")
    id("com.google.dagger.hilt.android")
    id("dagger.hilt.android.plugin")
}

// Google's sample ids: always test ads. Real ones in development can get the AdMob account suspended.
// The ad unit is the Ad Manager one because AdMob's (ca-app-pub-3940256099942544/2247696110) returned
// only "Internal error" in December 2026, even in an app with nothing but Google's own example
val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val testNativeAdUnitId = "/21775744923/example/native"

android {
    namespace = "com.example.rentalreview"
    compileSdk = 36

    defaultConfig {
        // Can never change once published. The code keeps its package (the namespace)
        applicationId = "com.habitold.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "com.example.rentalreview.HiltTestRunner"
    }

    signingConfigs {
        // The key stays out of the repository. Without the property the release is not signed
        providers.gradleProperty("uploadKeyProperties").orNull?.let { path ->
            val key = Properties().apply { file(path).inputStream().use(::load) }
            create("upload") {
                storeFile = file(key.getProperty("storeFile"))
                storePassword = key.getProperty("password")
                keyAlias = key.getProperty("keyAlias")
                keyPassword = key.getProperty("password")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["adMobAppId"] = testAdMobAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$testAdMobAppId\"")
            buildConfigField("String", "NATIVE_AD_UNIT_ID", "\"$testNativeAdUnitId\"")
        }
        release {
            // From gradle.properties. Without them the release has no ads
            val appId = providers.gradleProperty("adMobAppId").getOrElse("")
            val adUnitId = providers.gradleProperty("adMobNativeAdUnitId").getOrElse("")
            manifestPlaceholders["adMobAppId"] = appId.ifEmpty { testAdMobAppId }
            buildConfigField("String", "ADMOB_APP_ID", "\"$appId\"")
            buildConfigField("String", "NATIVE_AD_UNIT_ID", "\"$adUnitId\"")
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // Lets people choose the language of the app in the Android 13+ settings
    androidResources {
        generateLocaleConfig = true
    }
    compileOptions {
        // java.time on Android 7 (API 24 and 25)
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            // Use legacy packaging for JNI libraries to improve compatibility with
            // some third-party native libraries that may not be page-aligned inside AARs.
            // This will keep the .so files in the APK in the traditional layout which
            // can avoid ELF alignment/runtime loading warnings on some devices.
            useLegacyPackaging = true
        }
    }
}

dependencies {

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    
    // Explicitly add 16 KB compatible versions for libraries mentioned in warnings
    implementation("androidx.graphics:graphics-path:1.1.0")
    implementation("com.facebook.fresco:fresco:3.7.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.7.0")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.cloudinary:cloudinary-android:3.1.2")

    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    // Import the Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:33.13.0"))

    implementation(libs.androidx.hilt.navigation.compose)


    // Add the dependency for the Firebase SDK for Google Analytics
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Hilt para testes de instrumentação
    androidTestImplementation("com.google.dagger:hilt-android-testing:2.55")
    kaptAndroidTest("com.google.dagger:hilt-compiler:2.55")
    androidTestImplementation(libs.androidx.runner)

    implementation("com.google.dagger:hilt-android:2.55")
    kapt("com.google.dagger:hilt-android-compiler:2.55")

    testImplementation ("org.mockito:mockito-core:5.5.0")
    testImplementation ("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation ("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.3.9")

}
