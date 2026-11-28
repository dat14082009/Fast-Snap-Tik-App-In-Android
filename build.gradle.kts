// Root build file: plugin versions only. Module build files apply the plugins.
// AGP 9 has Kotlin built in, so org.jetbrains.kotlin.android is intentionally NOT listed.
plugins {
    id("com.android.application") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10" apply false
    id("com.google.devtools.ksp") version "2.3.10" apply false
}
