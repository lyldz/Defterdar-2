// Top-level build file bridging AI Studio root Gradle builds to android/app.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.compose.compiler) apply false
  alias(libs.plugins.kotlin.serialization) apply false
}

subprojects {
  if (name == "app") {
    val srcApkProvider = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
    val dstApkFile = rootProject.layout.projectDirectory
      .file("app/build/outputs/apk/debug/app-debug.apk").asFile
    tasks.matching { it.name == "assembleDebug" }.configureEach {
      doLast {
        val src = srcApkProvider.get().asFile
        if (src.exists()) {
          dstApkFile.parentFile.mkdirs()
          src.copyTo(dstApkFile, overwrite = true)
        }
      }
    }
  }
}
