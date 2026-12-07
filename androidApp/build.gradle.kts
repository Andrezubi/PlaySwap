import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import com.google.protobuf.gradle.id

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.google.protobuf)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.firebase.config)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.11.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.11.1")
    androidTestImplementation(libs.koin.core)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation("androidx.test:runner:1.7.0")

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    implementation(platform(libs.firebase.bom))
    implementation("com.google.firebase:firebase-firestore")

    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.grpc.protobuf.lite)
    implementation(libs.protobuf.kotlin.lite)
    implementation(libs.grpc.kotlin.stub)
    implementation(libs.grpc.okhttp)
    implementation(libs.androidx.lifecycle.runtime.ktx)
}

android {
    namespace = "ucb.playswap"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "ucb.playswap"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["playSwapApiUrl"] = providers.gradleProperty("playSwapApiUrl").orElse("https://vertical-bucket-oxymoron.ngrok-free.dev/").get()
        manifestPlaceholders["playSwapFallbackApiUrl"] = providers.gradleProperty("playSwapFallbackApiUrl").orElse("http://127.0.0.1:5080/").get()
        versionCode = 1
        versionName = "1.0"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["playSwapApiUrl"] = providers.gradleProperty("playSwapApiUrl").orElse("https://vertical-bucket-oxymoron.ngrok-free.dev/").get()
            manifestPlaceholders["playSwapFallbackApiUrl"] = providers.gradleProperty("playSwapFallbackApiUrl").orElse("http://127.0.0.1:5080/").get()
        }
        release {
            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

protobuf {
    protoc {
        artifact =
            "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }

    plugins {
        id("grpc") {
            artifact =
                "io.grpc:protoc-gen-grpc-java:${libs.versions.grpc.get()}"
        }

        id("grpckt") {
            artifact =
                "io.grpc:protoc-gen-grpc-kotlin:${libs.versions.grpcKotlin.get()}:jdk8@jar"
        }
    }

    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                maybeCreate("java").apply {
                    option("lite")
                }

                maybeCreate("kotlin").apply {
                    option("lite")
                }
            }

            task.plugins {
                id("grpc") {
                    option("lite")
                }

                id("grpckt") {
                    option("lite")
                }
            }
        }
    }
}
