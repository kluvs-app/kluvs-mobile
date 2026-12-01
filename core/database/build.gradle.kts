plugins {
    id("kluvs.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidxRoom)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)

            implementation(libs.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {

        }
        // Host unit tests run on a JVM, where the Android artifact of the bundled driver has no
        // native library; the JVM one does, so migration tests can open a real SQLite database.
        getByName("androidUnitTest").dependencies {
            implementation(libs.androidx.sqlite.bundled.jvm)
        }
        iosMain.dependencies {

        }
    }
}

// KSP configuration for Room
dependencies {
    add("kspCommonMainMetadata", libs.room.compiler)
    add("kspAndroid", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspIosX64", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
}

// Room schema export configuration
android {
    namespace = "com.ivangarzab.kluvs.database"
}

room {
    schemaDirectory("$projectDir/schemas")
}
