import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val apkAbi = providers.gradleProperty("apkAbi").getOrElse("universal")
val supportedAbis = setOf("arm64-v8a", "x86_64")
require(apkAbi == "universal" || apkAbi in supportedAbis) { "Unsupported apkAbi: $apkAbi" }

android {
    namespace = "com.houvven.guise"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.kiri.project.guisex"
        minSdk = 29
        targetSdk = 37
        val versionConfig = getVersionConfig()
        versionCode = providers.gradleProperty("versionCodeOverride").orNull?.toInt()
            ?: run {
                val base = versionConfig["versionCodeBase"] as String
                val count = providers.exec {
                    workingDir(rootProject.projectDir)
                    commandLine("git", "rev-list", "--count", "$base..HEAD")
                    isIgnoreExitValue = true
                }
                check(count.result.get().exitValue == 0) {
                    "Unable to count GuiseX commits. Fetch the full Git history or pass -PversionCodeOverride."
                }
                count.standardOutput.asText.get().trim().toInt().also {
                    require(it > 0) { "Version code must be positive." }
                }
            }
        versionName = providers.gradleProperty("versionNameOverride").orNull
            ?: versionConfig["versionName"].toString()

        val prerelease = versionConfig["prerelease"]?.toString()?.toBooleanStrict()
            ?: versionName.orEmpty().contains('-')
        buildConfigField("boolean", "IS_PRERELEASE", prerelease.toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        buildConfigField("String", "APK_ABI", "\"$apkAbi\"")
        ndk {
            abiFilters += if (apkAbi == "universal") supportedAbis else setOf(apkAbi)
        }

    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            setProguardFiles(
                listOf(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro"
                )
            )
        }

    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            merges += "META-INF/xposed/*"
            excludes += "/kotlin/**"
            excludes += "/*.txt"
            excludes += "/*.bin"
        }
    }
}

tasks.register("updateVersion") {
    doLast {
        val versionConfig = Properties()
        val file = rootProject.file("./app/version.properties")
        file.inputStream().use { versionConfig.load(it) }

        val versionName = versionConfig["versionName"].toString()
        val versionNameSplit = versionName.split(".")
        val (major, minor, patch) = versionNameSplit
        versionConfig["versionName"] = when {
            patch.toInt() < 9 -> "$major.$minor.${patch.toInt() + 1}"
            minor.toInt() < 9 -> "$major.${minor.toInt() + 1}.0"
            else -> "${major.toInt() + 1}.0.0"
        }
        file.outputStream().use { versionConfig.store(it, null) }
        println("Version updated to ${versionConfig["versionName"]}")
    }
}

dependencies {

    val roomVersion = "2.8.5"


    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
    implementation(project(":ktx-xposed"))
    implementation("com.tencent:mmkv:2.4.1")
    // implementation("io.github.admin4j:http:0.4.0")

    // Kotlin-serilization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.google.zxing:core:3.5.4")
    val cameraXVersion = "1.6.1"
    implementation("androidx.camera:camera-camera2:$cameraXVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraXVersion")
    implementation("androidx.camera:camera-view:$cameraXVersion")

    implementation("androidx.room:room-runtime:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")


    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.activity:activity-compose:1.13.0")

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    listOf("miuix-ui", "miuix-glass", "miuix-blur", "miuix-preference", "miuix-icons-symbol", "miuix-nav").forEach { artifact ->
        implementation("top.yukonga.miuix.kmp:$artifact:0.9.5-rc06") {
            exclude(group = "org.jetbrains.compose.material3", module = "material3-window-size-class")
        }
    }
    implementation("org.commonmark:commonmark:0.26.0")

    implementation("androidx.navigationevent:navigationevent-compose:1.2.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "false")
}

val verifyReleaseXposedEntries = tasks.register("verifyReleaseXposedEntries") {
    group = "verification"
    description = "Verifies LSPosed entry points while allowing private runtime details to be obfuscated."
    dependsOn("mergeReleaseComposeMapping")

    val entryList = layout.projectDirectory.file("src/main/resources/META-INF/xposed/java_init.list")
    val mapping = layout.buildDirectory.file("outputs/mapping/release/mapping.txt")
    inputs.file(entryList)
    inputs.file(mapping)

    doLast {
        val mappingLines = mapping.get().asFile.readLines()
        val mappingLineSet = mappingLines.toHashSet()
        val entries = entryList.asFile.readLines()
            .map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith('#') }
        check(entries.isNotEmpty()) { "META-INF/xposed/java_init.list contains no entries" }
        entries.forEach { entry ->
            check("$entry -> $entry:" in mappingLineSet) {
                "R8 renamed or removed LSPosed entry point $entry"
            }
        }


        val privateEntryMethods = listOf(
            "attachLogContextWhenReady",
            "createHook",
            "currentApplication",
            "scheduleProcessExit",
        )
        privateEntryMethods.forEach { methodName ->
            check(mappingLines.none { it.trimEnd().endsWith(" -> $methodName") }) {
                "R8 unexpectedly retained private LSPosed implementation name $methodName"
            }
        }

        listOf(
            "com.houvven.guise.xposed.config.ModuleConfig",
            "com.houvven.guise.xposed.config.ModuleConfigState",
            "com.houvven.guise.xposed.config.ModuleConfigManager",
            "com.houvven.guise.xposed.config.HooksValue",
        ).forEach { className ->
            check("$className -> $className:" !in mappingLineSet) {
                "R8 unexpectedly retained target-visible config class name $className"
            }
        }
    }
}

tasks.matching { it.name == "packageRelease" }.configureEach {
    dependsOn(verifyReleaseXposedEntries)
}

fun getVersionConfig(): Map<*, *> {
    val versionConfig = Properties()
    rootProject.file("app/version.properties").inputStream().use {
        versionConfig.load(it)
        return versionConfig.toMap()
    }
}
