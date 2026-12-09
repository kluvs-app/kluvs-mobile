plugins {
    id("kluvs.kmp.library")
    alias(libs.plugins.mokkery)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            implementation(project(":core:navigation"))
            implementation(project(":core:auth"))
            implementation(project(":core:storage"))
            implementation(project(":core:data"))
            implementation(project(":core:network"))
            implementation(project(":core:api"))

            implementation(libs.ktor.client.core)
            implementation(libs.supabase.functions)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization)

            implementation(libs.koin)
            implementation(libs.bark)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            // The push provider: FCM tokens and messages
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.messaging)
            implementation(libs.androidx.core)
            implementation(libs.koin.android)
        }
        iosMain.dependencies {

        }
    }
}
