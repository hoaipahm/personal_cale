import groovy.xml.XmlParser
import org.gradle.api.GradleException
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.moc.calendar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moc.calendar"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) {
            val cleanedText = keystorePropsFile.readText(Charsets.UTF_8).removePrefix("\uFEFF")
            cleanedText.reader().use { load(it) }
        }
    }
    val releaseStorePath = keystoreProps.getProperty("storeFile")
        ?: System.getenv("MOC_KEYSTORE_PATH")
    val releaseStorePass = keystoreProps.getProperty("storePassword")
        ?: System.getenv("MOC_KEYSTORE_PASSWORD")
    val releaseKeyAlias = keystoreProps.getProperty("keyAlias")
        ?: System.getenv("MOC_KEY_ALIAS")
    val releaseKeyPass = keystoreProps.getProperty("keyPassword")
        ?: System.getenv("MOC_KEY_PASSWORD")
    val hasReleaseSigning = !releaseStorePath.isNullOrBlank() &&
        !releaseStorePass.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPass.isNullOrBlank() &&
        rootProject.file(releaseStorePath).exists()
    if (keystorePropsFile.exists() && !hasReleaseSigning) {
        throw GradleException("keystore.properties exists but release signing config is invalid or keystore file is missing.")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStorePath!!)
                storePassword = releaseStorePass
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

/**
 * Verifies that all 7 required languages (en base + vi, fr, zh-rCN, ja, nl-rBE, de)
 * plus optional zh-rTW contain every string and plural key with no duplicates or empties.
 */
tasks.register("checkTranslationCompleteness") {
    group = "verification"
    description = "Fails the build if any string or plural key is missing, empty, or duplicated in any required language."

    doLast {
        val resDir = file("src/main/res")
        val requiredQualifiers = listOf(
            "values-vi",
            "values-fr",
            "values-zh-rCN",
            "values-zh-rTW",
            "values-ja",
            "values-nl-rBE",
            "values-de"
        )
        val parser = XmlParser()

        fun extractKeys(xmlFile: File, tag: String): Pair<List<String>, List<String>> {
            if (!xmlFile.exists()) return emptyList<String>() to emptyList()
            val root = parser.parse(xmlFile)
            val keys = mutableListOf<String>()
            val empties = mutableListOf<String>()
            root.children().forEach { node ->
                if (node is groovy.util.Node && node.name() == tag) {
                    val name = node.attribute("name")?.toString().orEmpty()
                    keys.add(name)
                    if (tag == "string" && node.text().isBlank()) {
                        empties.add(name)
                    }
                }
            }
            return keys to empties
        }

        val baseStringsFile = File(resDir, "values/strings.xml")
        val basePluralsFile = File(resDir, "values/plurals.xml")
        val (baseStrings, baseEmptyStrings) = extractKeys(baseStringsFile, "string")
        val (basePlurals, _) = extractKeys(basePluralsFile, "plurals")

        if (baseEmptyStrings.isNotEmpty()) {
            throw GradleException("Empty strings in values/strings.xml: $baseEmptyStrings")
        }

        val errors = mutableListOf<String>()
        for (qualifier in requiredQualifiers) {
            val sFile = File(resDir, "$qualifier/strings.xml")
            val pFile = File(resDir, "$qualifier/plurals.xml")
            if (!sFile.exists()) {
                errors.add("Missing file: $qualifier/strings.xml")
                continue
            }
            if (!pFile.exists()) {
                errors.add("Missing file: $qualifier/plurals.xml")
            }

            val (keys, empties) = extractKeys(sFile, "string")
            val dupes = keys.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            val missing = baseStrings.toSet() - keys.toSet()
            val extra = keys.toSet() - baseStrings.toSet()

            if (dupes.isNotEmpty()) errors.add("$qualifier/strings.xml duplicates: $dupes")
            if (empties.isNotEmpty()) errors.add("$qualifier/strings.xml empty values: $empties")
            if (missing.isNotEmpty()) errors.add("$qualifier/strings.xml missing keys: $missing")
            if (extra.isNotEmpty()) errors.add("$qualifier/strings.xml unused/extra keys: $extra")

            val (pKeys, _) = extractKeys(pFile, "plurals")
            val pMissing = basePlurals.toSet() - pKeys.toSet()
            if (pMissing.isNotEmpty()) errors.add("$qualifier/plurals.xml missing keys: $pMissing")
        }

        if (errors.isNotEmpty()) {
            throw GradleException("Translation completeness check FAILED:\n - " + errors.joinToString("\n - "))
        } else {
            println("Translation completeness OK: ${baseStrings.size} strings, ${basePlurals.size} plurals verified across ${requiredQualifiers.size} locales + base English.")
        }
    }
}

tasks.named("preBuild") {
    dependsOn("checkTranslationCompleteness")
}
