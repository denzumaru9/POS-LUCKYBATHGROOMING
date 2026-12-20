import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val creatorLocalProperties = Properties().apply {
    val secretFile = rootProject.file("creator.local.properties")
    if (secretFile.isFile) secretFile.inputStream().use { load(it) }
}
val creatorUsername = providers.environmentVariable("LUCKYPET_CREATOR_USERNAME")
    .orElse(creatorLocalProperties.getProperty("creator.username", ""))
.get()
val creatorPassword = providers.environmentVariable("LUCKYPET_CREATOR_PASSWORD")
    .orElse(creatorLocalProperties.getProperty("creator.password", ""))
.get()
fun asBuildConfigString(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

android {
    namespace = "com.luckybathgrooming.pos"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.luckybathgrooming.pos"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "CREATOR_USERNAME", "\"\"")
        buildConfigField("String", "CREATOR_PASSWORD", "\"\"")
    }
    buildFeatures { compose = true; buildConfig = true }

    // Robolectric fetches Android runtime jars outside Gradle's dependency
    // resolver. Use Maven Central's canonical host rather than repo1's alias.
    testOptions {
        unitTests.all { testTask ->
            testTask.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
            testTask.systemProperty("robolectric.dependency.repo.id", "central")
            testTask.systemProperty("robolectric.logging.enabled", "true")
        }
    }
    buildTypes {
        debug {
            buildConfigField("String", "CREATOR_USERNAME", asBuildConfigString(creatorUsername))
            buildConfigField("String", "CREATOR_PASSWORD", asBuildConfigString(creatorPassword))
        }
        release {
            buildConfigField("String", "CREATOR_USERNAME", "\"\"")
            buildConfigField("String", "CREATOR_PASSWORD", "\"\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.sqlite:sqlite-framework:2.7.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
