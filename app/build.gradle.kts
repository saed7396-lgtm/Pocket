plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val pocketPython = providers.gradleProperty("pocketPython")
    .orElse(providers.environmentVariable("PYTHON"))
    .orElse(if (System.getProperty("os.name").startsWith("Windows")) "py" else "python3")

fun registerSpriteImporter(taskName: String, script: String) = tasks.register<Exec>(taskName) {
    group = "build setup"
    description = "Validate and import generated sprite resources from retained source archives."
    workingDir(rootProject.projectDir)
    commandLine(pocketPython.get(), script)
    doFirst {
        val python = pocketPython.get()
        val check = try {
            ProcessBuilder(python, "-c", "import PIL")
                .directory(rootProject.projectDir)
                .redirectErrorStream(true)
                .start()
        } catch (error: Exception) {
            throw GradleException("Python 3 with Pillow is required. Install Python/Pillow or set -PpocketPython=/path/to/python.", error)
        }
        val output = check.inputStream.bufferedReader().use { it.readText() }
        if (check.waitFor() != 0) {
            throw GradleException("Python 3 with Pillow is required. Run '$python -m pip install Pillow'. $output")
        }
    }
}

val generateSplitGolemPack = registerSpriteImporter("generateSplitGolemPack", "tools/generate_split_golem_pack.py")
val importRegularSpritePacks = registerSpriteImporter("importRegularSpritePacks", "tools/import_character_sprite_packs.py")
val importSpecialCharacterPacks = registerSpriteImporter("importSpecialCharacterPacks", "tools/import_special_character_packs.py")

tasks.named("preBuild").configure {
    dependsOn(generateSplitGolemPack, importRegularSpritePacks, importSpecialCharacterPacks)
}
val releaseStoreFile = System.getenv("POCKET_RELEASE_STORE_FILE")
val releaseStorePassword = System.getenv("POCKET_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("POCKET_RELEASE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("POCKET_RELEASE_KEY_PASSWORD")
val releaseTag = System.getenv("POCKET_RELEASE_TAG")?.trim()?.removePrefix("v")
val releaseVersionName = releaseTag?.also {
    require(Regex("""\d+\.\d+\.\d+""").matches(it)) {
        "POCKET_RELEASE_TAG must use stable semantic versioning: vMAJOR.MINOR.PATCH"
    }
}
val releaseVersionParts = releaseVersionName?.split('.')?.map {
    it.toLongOrNull() ?: error("Release version components must be valid integers.")
}
val releaseVersionCode = releaseVersionParts?.let { parts ->
    require(parts.size == 3 && parts.all { it in 0L..999L }) {
        "Release version components must each be between 0 and 999."
    }
    val code = parts[0] * 1_000_000L + parts[1] * 1_000L + parts[2]
    require(code in 22L..2_100_000_000L) {
        "Release version maps outside Android's supported versionCode range or is not newer than the existing app."
    }
    code.toInt()
}
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.mikazuki.pocketfamiliar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mikazuki.pocketfamiliar"
        minSdk = 26
        targetSdk = 35
        versionCode = releaseVersionCode ?: 5002000
        versionName = releaseVersionName ?: "5.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(requireNotNull(releaseStoreFile))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("main") {
            kotlin.srcDirs("src/main/kotlin")
        }
        getByName("test") {
            kotlin.srcDirs("src/test/kotlin")
        }
        getByName("androidTest") {
            kotlin.srcDirs("src/androidTest/kotlin")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.documentfile)
    implementation(libs.haze)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
