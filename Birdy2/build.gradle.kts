// build.gradle.kts (root)
fun plugins() {
    // Nothing here; all plugins handled in module/app




    plugins {
        // ...

        // Add the dependency for the Google services Gradle plugin
        id("com.google.gms.google-services") version "4.4.4" apply false

    }
}
