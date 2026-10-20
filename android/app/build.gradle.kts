plugins { id("com.android.application"); kotlin("android"); id("org.jetbrains.kotlin.plugin.compose"); id("com.google.dagger.hilt.android"); id("com.google.devtools.ksp") }
android {
    namespace = "com.signkorean.app"
    compileSdk = 36
    defaultConfig { applicationId = "com.signkorean.prototype"; minSdk = 29; targetSdk = 36; versionCode = 1; versionName = "0.1.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
    testOptions { animationsDisabled = true }
}
kotlin { jvmToolchain(21) }
abstract class PrepareContent @javax.inject.Inject constructor(private val execOps:org.gradle.process.ExecOperations) : DefaultTask() {
    @get:org.gradle.api.tasks.Internal abstract val repositoryRoot: DirectoryProperty
    @get:org.gradle.api.tasks.OutputDirectory abstract val assetsDirectory: DirectoryProperty
    @get:org.gradle.api.tasks.OutputDirectory abstract val resourcesDirectory: DirectoryProperty
    @get:org.gradle.api.tasks.InputFiles
    @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    abstract val inputsFromRepository: ConfigurableFileCollection
    @org.gradle.api.tasks.TaskAction fun prepare() {
        execOps.exec {
            workingDir(repositoryRoot.get().asFile)
            commandLine("python3", "tools/prepare-android-content.py")
        }
    }
}
val prepareContent = tasks.register<PrepareContent>("prepareContent") {
    repositoryRoot.set(rootDir.parentFile)
    assetsDirectory.set(layout.buildDirectory.dir("generated/signContent/assets"))
    resourcesDirectory.set(layout.buildDirectory.dir("generated/signContent/res"))
    inputsFromRepository.from(fileTree(rootDir.parentFile.resolve("assets/photos")),fileTree(rootDir.parentFile.resolve("assets/quiz")),fileTree(rootDir.parentFile.resolve("assets/audio")),fileTree(rootDir.parentFile.resolve("content")),rootDir.parentFile.resolve("tools/prepare-android-content.py"))
}
androidComponents {
    onVariants(selector().all()) { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(prepareContent, PrepareContent::assetsDirectory)
        variant.sources.res?.addGeneratedSourceDirectory(prepareContent, PrepareContent::resourcesDirectory)
    }
}
dependencies {
    implementation(project(":core")); implementation(project(":adapters"))
    implementation("androidx.room:room-runtime:${libs.versions.room.get()}")
    implementation("androidx.media3:media3-common:${libs.versions.media3.get()}")
    implementation(platform("androidx.compose:compose-bom:${libs.versions.compose.get()}"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.dagger:hilt-android:${libs.versions.hilt.get()}")
    ksp("com.google.dagger:hilt-compiler:${libs.versions.hilt.get()}")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.coroutines.get()}")
    androidTestImplementation(platform("androidx.compose:compose-bom:${libs.versions.compose.get()}"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}

val verifyReleaseContent by tasks.registering(Exec::class) {
    workingDir(rootDir.parentFile)
    commandLine("python3", "tools/verify-release-readiness.py")
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseContent) }
