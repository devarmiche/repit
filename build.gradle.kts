// SPDX-License-Identifier: GPL-3.0-or-later

buildscript {
    dependencies {
        // Raises the Kotlin version that the Android Gradle plugin bundles.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
        licenseHeader("// SPDX-License-Identifier: GPL-3.0-or-later\n\n")
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
        licenseHeader(
            "// SPDX-License-Identifier: GPL-3.0-or-later\n\n",
            "(import|plugins|buildscript|pluginManagement)",
        )
    }
}
