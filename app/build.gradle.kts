import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val jadxCoreRaw by configurations.creating {
    isTransitive = false
}

configurations.configureEach {
    if (name != "jadxCoreRaw") {
        exclude(group = "io.github.skylot", module = "jadx-core")
    }
    exclude(group = "junit", module = "junit")
    exclude(group = "org.hamcrest", module = "hamcrest-core")
    exclude(group = "org.antlr", module = "antlr")
    exclude(group = "antlr", module = "antlr")
    exclude(group = "org.antlr", module = "ST4")
    exclude(group = "org.antlr", module = "stringtemplate")
}

val jadxCorePatchedFile = layout.buildDirectory.file("patched-libs/jadx-core-1.5.6-android.jar")

val stripJadx9Patch = tasks.register("stripJadx9Patch") {
    inputs.files(jadxCoreRaw)
    outputs.file(jadxCorePatchedFile)
    doLast {
        val srcJar = jadxCoreRaw.singleFile
        val outJar = jadxCorePatchedFile.get().asFile
        outJar.parentFile.mkdirs()
        ZipFile(srcJar).use { zin ->
            ZipOutputStream(outJar.outputStream().buffered()).use { zout ->
                val entries = zin.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.name.startsWith("jadx/core/utils/android/Res9patchStreamDecoder")) {
                        continue
                    }
                    val newEntry = ZipEntry(entry.name)
                    zout.putNextEntry(newEntry)
                    if (!entry.isDirectory) {
                        zin.getInputStream(entry).use { it.copyTo(zout) }
                    }
                    zout.closeEntry()
                }
            }
        }
    }
}

android {
    namespace = "com.jadxmobile.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.jadxmobile.spndey"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.5.7-compose"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/versions/**",
                "META-INF/maven/**",
                "META-INF/proguard/**",
                "META-INF/com.android.tools/**",
                "META-INF/native-image/**",
                "google/protobuf/**",
                "module-info.class",
                "**/*.proto"
            )
            merges += "META-INF/services/*"
        }
    }
}

dependencies {
    jadxCoreRaw(libs.jadx.core)
    implementation(files(jadxCorePatchedFile) {
        builtBy(stripJadx9Patch)
    })

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)

    implementation(libs.jadx.input.api)
    implementation(libs.jadx.zip)
    implementation(libs.jadx.dex.input)
    implementation(libs.jadx.smali.input)
    implementation(libs.jadx.java.input)
    implementation(libs.jadx.xapk.input)
    implementation(libs.jadx.apkm.input)
    implementation(libs.jadx.aab.input)
    implementation(libs.jadx.rename.mappings)
    implementation(libs.slf4j.simple)
    implementation(libs.gson)
    implementation(libs.apksig)
    implementation(libs.smali)
    implementation(libs.smali.baksmali)
    implementation(libs.smali.dexlib2)
}
