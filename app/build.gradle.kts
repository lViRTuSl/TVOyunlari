plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.virtus.tombala"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.virtus.tombala"
        minSdk = 23
        targetSdk = 35
        versionCode = 16
        versionName = "1.5.0"
        // Uygulamanın yeni sürüme baktığı adres; kaynak değişirse yalnız burası değişir
        buildConfigField("String", "UPDATE_URL", "\"https://api.github.com/repos/lViRTuSl/TombalaTV/releases/latest\"")
        manifestPlaceholders["duzHttp"] = "false"
        // Güncelleme denemesi: sanal TV'de yerel sunucudan yenilenecek eski sürüm
        if (project.hasProperty("eski")) {
            versionCode = 1; versionName = "0.9.0"
            buildConfigField("String", "UPDATE_URL", "\"http://10.0.2.2:8000/latest.json\"")
            manifestPlaceholders["duzHttp"] = "true"
        }
        resourceConfigurations += "tr"
    }
    signingConfigs {
        // Sabit anahtar: yeni sürüm eskisinin üstüne kurulabilsin. Depo özeldir.
        create("fixed") {
            storeFile = file("tombala.jks"); storePassword = "tombala"; keyAlias = "tombala"; keyPassword = "tombala"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("fixed")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.maxHeapSize = "3g"; it.testLogging { events("failed"); setExceptionFormat("full") } }
        }
    }
    lint { checkReleaseBuilds = false }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
