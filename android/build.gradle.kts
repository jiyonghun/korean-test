plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}
allprojects { dependencyLocking { lockAllConfigurations() } }


val formatter by configurations.creating { isTransitive = false }
dependencies { formatter("com.facebook:ktfmt:0.54:jar-with-dependencies") }
tasks.register<JavaExec>("formatKotlin") {
    classpath = formatter
    mainClass.set("com.facebook.ktfmt.cli.Main")
    args("--kotlinlang-style")
    args(fileTree(rootDir) { include("**/src/**/*.kt"); exclude("**/build/**") }.files.map { it.absolutePath }.sorted())
}
