import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val botUsername: String = providers.gradleProperty("payday.bot").get()
val startParameter: String = providers.gradleProperty("payday.startParameter").get()

require(Regex("[A-Za-z][A-Za-z0-9_]{3,31}").matches(botUsername)) { "payday.bot must be a Telegram username" }
require(startParameter == "start" || startParameter == "startapp") { "payday.startParameter must be start or startapp" }

val signingEnv = listOf("SIGNING_STORE_FILE", "SIGNING_STORE_PASSWORD", "SIGNING_KEY_ALIAS", "SIGNING_KEY_PASSWORD")
    .associateWith { providers.environmentVariable(it).orNull?.takeIf(String::isNotBlank) }

android {
    namespace = "xyz.paydaywebapp.sbp"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "xyz.paydaywebapp.sbp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BOT_USERNAME", "\"$botUsername\"")
        buildConfigField("String", "START_PARAMETER", "\"$startParameter\"")
    }

    signingConfigs {
        if (signingEnv.values.all { it != null }) {
            create("release") {
                storeFile = file(signingEnv.getValue("SIGNING_STORE_FILE")!!)
                storePassword = signingEnv.getValue("SIGNING_STORE_PASSWORD")
                keyAlias = signingEnv.getValue("SIGNING_KEY_ALIAS")
                keyPassword = signingEnv.getValue("SIGNING_KEY_PASSWORD")
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        localeFilters += listOf("ru", "en")
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin")
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        checkReleaseBuilds = true
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val task = tasks.register<GenerateBankLinks>("generate${name}BankLinks") {
            directory.set(layout.projectDirectory.file("nspk/c2bmembers.json"))
            namespace.set(variant.namespace)
        }
        variant.sources.kotlin?.addGeneratedSourceDirectory(task, GenerateBankLinks::sources)
        variant.sources.manifests.addGeneratedManifestFile(task, GenerateBankLinks::manifest)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.espresso.intents)
    androidTestImplementation(libs.androidx.test.uiautomator)
}

abstract class GenerateBankLinks : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val directory: RegularFileProperty

    @get:Input
    abstract val namespace: Property<String>

    @get:OutputDirectory
    abstract val sources: DirectoryProperty

    @get:OutputFile
    abstract val manifest: RegularFileProperty

    private data class Entry(val schema: String, val name: String)

    @TaskAction
    fun generate() {
        val root = JsonSlurper().parse(directory.get().asFile, "UTF-8") as Map<*, *>
        val entries = (root["dictionary"] as List<*>).map { item ->
            val bank = item as Map<*, *>
            val schema = bank["schema"] as? String
            val name = (bank["bankName"] as? String)?.trim()
            require(schema != null && schemaPattern.matches(schema)) { "Bad schema: $schema" }
            require(!name.isNullOrEmpty() && name.none { it < ' ' }) { "Bad bank name for $schema" }
            Entry(schema, name)
        }
        require(entries.isNotEmpty()) { "Bank list is empty" }
        require(entries.map { it.schema }.toSet().size == entries.size) { "Duplicate schemas" }
        val pkg = namespace.get()
        writeSources(pkg, entries)
        writeManifest(pkg, entries)
    }

    private fun writeSources(pkg: String, entries: List<Entry>) {
        val dir = sources.get().asFile.resolve(pkg.replace('.', '/'))
        dir.deleteRecursively()
        dir.mkdirs()
        val lines = buildList {
            add("package $pkg")
            add("")
            add("internal object BankDirectory {")
            add("")
            add("    const val ALIAS_PREFIX = ${quote("$pkg.$ALIAS_PACKAGE.")}")
            add("")
            add("    val banks: List<Bank> = listOf(")
            entries.forEach { add("        Bank(${quote(it.schema)}, ${quote(it.name)}),") }
            add("    )")
            add("}")
        }
        dir.resolve("BankDirectory.kt").writeText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun writeManifest(pkg: String, entries: List<Entry>) {
        val lines = buildList {
            add("""<?xml version="1.0" encoding="utf-8"?>""")
            add("""<manifest xmlns:android="http://schemas.android.com/apk/res/android">""")
            add("    <queries>")
            entries.forEach {
                add("        <intent>")
                add("""            <action android:name="android.intent.action.VIEW" />""")
                add("""            <data android:scheme="${it.schema}" />""")
                add("        </intent>")
            }
            add("    </queries>")
            add("    <application>")
            entries.forEach {
                add("        <activity-alias")
                add("""            android:name="$pkg.$ALIAS_PACKAGE.${it.schema}"""")
                add("""            android:enabled="false"""")
                add("""            android:exported="true"""")
                add("""            android:targetActivity="$pkg.LinkActivity">""")
                add("            <intent-filter>")
                add("""                <action android:name="android.intent.action.VIEW" />""")
                add("""                <category android:name="android.intent.category.DEFAULT" />""")
                add("""                <category android:name="android.intent.category.BROWSABLE" />""")
                add("""                <data android:scheme="${it.schema}" />""")
                add("            </intent-filter>")
                add("        </activity-alias>")
            }
            add("    </application>")
            add("</manifest>")
        }
        manifest.get().asFile.apply { parentFile.mkdirs() }.writeText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun quote(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("$", "\\$")
        .let { "\"$it\"" }

    private companion object {
        const val ALIAS_PACKAGE = "links"
        val schemaPattern = Regex("bank[0-9]{12}")
    }
}
