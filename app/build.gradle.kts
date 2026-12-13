import java.util.Properties

plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")
val localSecrets = Properties().apply { rootProject.file("secrets.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
val mapsKey = localSecrets.getProperty("MAPS_API_KEY") ?: System.getenv("MAPS_API_KEY") ?: "NOT_CONFIGURED"
android {
    namespace = "com.example.heritagequest"
    compileSdk = 35
    defaultConfig { applicationId = "com.example.heritagequest"; minSdk = 26; targetSdk = 34; versionCode = 3; versionName = "1.2"; manifestPlaceholders["MAPS_API_KEY"] = mapsKey }
    sourceSets.getByName("test").java.srcDir(rootProject.file("checks"))
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("com.google.android.gms:play-services-maps:19.2.0")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
}
