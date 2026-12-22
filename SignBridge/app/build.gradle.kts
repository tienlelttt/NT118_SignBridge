import java.util.Properties

plugins {
    id("com.android.application")
}

// Firebase chỉ bật khi đã có file cấu hình thật (tải từ Firebase Console, KHÔNG commit).
// Không có file: bản debug tự nối Firebase Emulator (project demo-signbridge), bản release chạy offline.
val hasFirebaseConfig = file("google-services.json").exists()
if (hasFirebaseConfig) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// Khóa ký bản phát hành: SignBridge/keystore.properties (storeFile, storePassword, keyAlias, keyPassword), không commit.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.signbridge"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.signbridge"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
        buildConfigField("boolean", "HAS_FIREBASE_CONFIG", hasFirebaseConfig.toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.containsKey("storeFile")) create("release") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true // java.time trên Android 7
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    androidResources {
        // Mô hình .tflite/.task/.bin phải để nguyên (không nén) để map trực tiếp vào bộ nhớ
        noCompress += listOf("tflite", "task", "bin")
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.preference:preference:1.2.1")
    implementation("androidx.work:work-runtime:2.10.5")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    val camerax = "1.4.2"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Bản này cung cấp thư viện native cho cả điện thoại ARM và giả lập x86_64.
    implementation("com.google.mediapipe:tasks-vision:0.10.35")
    implementation("com.google.ai.edge.litert:litert:1.4.0") // TensorFlow Lite đổi tên thành LiteRT, API giữ nguyên
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Tài khoản + lưu lịch sử/tiến độ học (chỉ khi người dùng đăng nhập), proxy AI qua Cloud Functions
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-functions")
    implementation("com.google.firebase:firebase-messaging") // thông báo video mới, bản cập nhật
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    // Crashlytics bắt buộc có plugin Gradle (build ID): chỉ thêm khi đã có cấu hình Firebase thật
    if (hasFirebaseConfig) implementation("com.google.firebase:firebase-crashlytics")
    debugImplementation("com.google.firebase:firebase-appcheck-debug")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.json:json:20240303") // android.jar chỉ có bản rỗng của org.json

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
