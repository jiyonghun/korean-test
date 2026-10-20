plugins { id("com.android.application"); kotlin("android"); id("org.jetbrains.kotlin.plugin.compose"); id("com.google.dagger.hilt.android"); id("com.google.devtools.ksp") }
android {
    namespace = "com.signkorean.app"
    compileSdk = 36
    defaultConfig { applicationId = "com.signkorean.prototype"; minSdk = 29; targetSdk = 36; versionCode = 1; versionName = "0.1.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/assets"))
    testOptions { animationsDisabled = true }
}
kotlin { jvmToolchain(21) }
val prepareContent by tasks.registering(Exec::class) {
    workingDir(rootDir.parentFile)
    commandLine("python3", "tools/prepare-android-content.py")
    inputs.files(fileTree("../../assets/photos"),fileTree("../../assets/quiz"),fileTree("../../assets/audio"),fileTree("../../content"))
    outputs.dir(layout.buildDirectory.dir("generated/assets"))
}
tasks.named("preBuild") { dependsOn(prepareContent) }
dependencies {
    implementation(project(":core")); implementation(project(":adapters"))
    implementation(platform("androidx.compose:compose-bom:2025.08.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.dagger:hilt-android:2.57.2")
    ksp("com.google.dagger:hilt-compiler:2.57.2")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.08.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
