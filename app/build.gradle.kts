plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("kotlin-kapt")
}

android {
    namespace = "com.example.habbittrackerapp"

    // ⬇️ Required by androidx.core 1.17.0 / core-ktx 1.17.0
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.habbittrackerapp"
        minSdk = 24
        // targetSdk can be updated independently; recommended to match 36
        targetSdk = 36

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)          // 1.17.0 requires compileSdk 36+
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    //for update-1.2
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    //for update-1.3
    implementation ("com.google.android.material:material:1.12.0")
    implementation ("com.google.code.gson:gson:2.10.1")
    
    //for update-1.5 - Custom mood chart (no external dependency needed)
    
    //for update-1.5 - Hydration reminders with WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.preference:preference-ktx:1.2.1")

    //for SQL LITE
    implementation("androidx.room:room-runtime:2.8.2")
    kapt("androidx.room:room-compiler:2.8.2")
    implementation("androidx.room:room-ktx:2.8.2")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
