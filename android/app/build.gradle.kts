plugins { id("com.android.application") }

android {
    namespace = "de.getraenke.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "de.getraenke.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
