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
        minSdk = 21
        targetSdk = 35
        versionCode = 37
        versionName = "1.22.0"
        // Uygulamanın yeni sürüme baktığı adres; kaynak değişirse yalnız burası değişir
        buildConfigField("String", "UPDATE_URL", "\"https://api.github.com/repositories/1509914598/releases/latest\"")
        // Ana ekrandaki "Uygulamayı indir" kodu: hep son sürümün sabit adlı dosyası (build.yml her yayına koyar)
        buildConfigField("String", "DOWNLOAD_URL", "\"https://github.com/lViRTuSl/TVOyunlari/releases/latest/download/TVOyunlari.apk\"")
        // TabuTV kelime kartları: kartlar/tabu.txt main dalında değişince uygulamalar kendiliğinden alır, sürüm gerekmez (iki adres, boşlukla)
        buildConfigField("String", "CARDS_URL", "\"https://raw.githubusercontent.com/lViRTuSl/TVOyunlari/main/kartlar/tabu.txt https://api.github.com/repositories/1509914598/contents/kartlar/tabu.txt\"")
        // scrubTV ek kelimeleri: kartlar/scrub-tr.txt ve scrub-en.txt de aynı yolla kendiliğinden yenilenir ({dil} yerine tr ya da en gelir)
        buildConfigField("String", "WORDS_URL", "\"https://raw.githubusercontent.com/lViRTuSl/TVOyunlari/main/kartlar/scrub-{dil}.txt https://api.github.com/repositories/1509914598/contents/kartlar/scrub-{dil}.txt\"")
        // Online oyunların aktarma sunucusu (sunucu/ klasörü, Cloudflare). Boşsa Online düğmesi çıkmaz; denemede -Ponline=http://… ile değişir
        buildConfigField("String", "ONLINE_URL", "\"${project.findProperty("online") ?: "https://tvoyunlari.lvirtusl.workers.dev"}\"")
        // Güncelleme denemesi: sanal TV'de yayındaki sürüme yenilenecek eski sürüm
        if (project.hasProperty("eski")) { versionCode = 1; versionName = "0.9.0" }
        resourceConfigurations += "tr"
    }
    // Aynı dosyanın kopyası uygulamanın içinde gider: ilk açılışta ve internetsiz de kart vardır
    sourceSets["main"].assets.srcDir("../kartlar")
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Depoda anahtar yok: burada geçici imza atılır, yayın APK'sını build.yml tools/imzala.sh ile
            // gizli kasadaki iki anahtarla (eski + yeni) yeniden imzalar.
            signingConfig = signingConfigs.getByName("debug")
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
    lint { checkReleaseBuilds = false; checkOnly += "NewApi"; abortOnError = false; textReport = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    // QR okuma (Apache-2.0). 3.4 ve sonrası Android 6'da çalışmaz
    implementation("com.google.zxing:core:3.3.3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
