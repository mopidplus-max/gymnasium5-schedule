plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ru.gymnasium5.schedule"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.gymnasium5.schedule"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        resourceConfigurations += listOf("ru", "en")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/schedule.jks")
            storePassword = "schedule2026"
            keyAlias = "schedule"
            keyPassword = "schedule2026"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = false
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            test.maxHeapSize = "2g"
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}

// Robolectric fetches its android-all jar at test time from Maven Central, which
// sometimes answers 429 to CI runners. Use the CI-prefetched jar when present,
// otherwise go through the Google mirror of Maven Central.
val robolectricDeps = rootProject.layout.projectDirectory.dir("robolectric-deps").asFile

tasks.withType<Test>().configureEach {
    val prefetched = robolectricDeps.listFiles()?.any { it.name.endsWith(".jar") } == true
    if (prefetched) {
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", robolectricDeps.absolutePath)
    } else {
        systemProperty(
            "robolectric.dependency.repo.url",
            "https://maven-central.storage-download.googleapis.com/maven2"
        )
        systemProperty("robolectric.dependency.repo.id", "central-mirror")
    }

    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = true
        showExceptions = true
        showCauses = true
    }
}
