plugins { id("com.android.application") }

android {
    namespace = "ps.covercallbig"
    compileSdk = 36
    defaultConfig {
        applicationId = "ps.covercallbig"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }
    // Signed with the local debug key; builds from another machine cannot update this one.
    buildTypes { release { signingConfig = signingConfigs.getByName("debug") } }
}
