import java.util.Properties

plugins { id("com.android.application") }

// The release key stays outside the repository (keys: storeFile, password, alias).
// Without it, release builds are signed with the local debug key.
val signing = file("${System.getProperty("user.home")}/.covercallbig-signing/signing.properties")
    .takeIf { it.exists() }?.let { f -> Properties().apply { f.inputStream().use(::load) } }

android {
    namespace = "ps.covercallbig"
    compileSdk = 36
    defaultConfig {
        applicationId = "ps.covercallbig"
        minSdk = 31
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }
    buildFeatures { buildConfig = true }
    // full: counts from the phone's call log (GitHub). play: counts calls made in the app (Google Play).
    flavorDimensions += "store"
    productFlavors {
        create("full") { dimension = "store"; buildConfigField("boolean", "CALL_LOG", "true") }
        create("play") { dimension = "store"; buildConfigField("boolean", "CALL_LOG", "false") }
    }
    signingConfigs {
        if (signing != null) create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("password")
            keyAlias = signing.getProperty("alias")
            keyPassword = signing.getProperty("password")
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug") }
    }
}
