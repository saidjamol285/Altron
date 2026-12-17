plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "uz.altron"
    compileSdk = 35
    defaultConfig {
        applicationId = "uz.altron"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation(project(":ui")); implementation(project(":voice"))
    listOf(":ai", ":router", ":device", ":memory").forEach { implementation(project(it)) }
}
