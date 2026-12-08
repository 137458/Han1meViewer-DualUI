@file:Suppress("UnstableApiUsage")

import Config.Version.createVersion
import Config.Version.source
import Config.isRelease
import Config.lastCommitSha
import com.android.build.api.variant.impl.VariantOutputImpl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.com.android.application)
    alias(libs.plugins.org.jetbrains.kotlin.plugin.parcelize)
    alias(libs.plugins.org.jetbrains.kotlin.plugin.serialization)
    alias(libs.plugins.com.google.devtools.ksp)
    alias(libs.plugins.com.google.dagger.hilt.android)
    alias(libs.plugins.compose.compiler)
    id("com.mikepenz.aboutlibraries.plugin") version "14.2.1"
    id("com.github.ben-manes.versions") version "0.54.0"
    id("io.github.takahirom.roborazzi")
}

// 仅在存在 google-services.json 时应用 Firebase 插件，避免未配置密钥文件时阻断本地测试与开发构建
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.com.google.gms.google.services.get().pluginId)
    apply(plugin = libs.plugins.com.google.firebase.crashlytics.get().pluginId)
    apply(plugin = libs.plugins.com.google.firebase.firebase.pref.get().pluginId)
}

android {
    // compile.sdk 可能是 "37.2" 这类次要版本：主版本走 compileSdk，次要版本走 compileSdkMinor
    val compileSdkSpec = property("compile.sdk").toString()
    compileSdk = compileSdkSpec.substringBefore('.').toIntOrNull()
    compileSdkMinor = compileSdkSpec.substringAfter('.', "0").toIntOrNull()

    val commitSha = if (isRelease) lastCommitSha else "b8eace8" // 方便调试

    // 先 Github Secrets 再读取环境变量，若没有则读取本地文件

    val githubToken = System.getenv("HA_GITHUB_TOKEN") ?: File(
        projectDir, "ha1_github_token.txt"
    ).checkIfExists()?.readText().orEmpty()


    defaultConfig {
        applicationId = "com.yenaly.han1meviewer"
        minSdk = property("min.sdk")?.toString()?.toIntOrNull()
        targetSdk = property("target.sdk")?.toString()?.toIntOrNull()
        val (code, name) = createVersion(major = 1, minor = 5, patch = 7)
        versionCode = code
        versionName = name

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "COMMIT_SHA", "\"$commitSha\"")
        buildConfigField("String", "VERSION_NAME", "\"${versionName}\"")
        buildConfigField("int", "VERSION_CODE", "$versionCode")
        buildConfigField("String", "HA_GITHUB_TOKEN", "\"${githubToken}\"")
        buildConfigField("String", "VERSION_SOURCE", "\"${source}\"")

        buildConfigField("int", "SEARCH_YEAR_RANGE_END", "${Config.thisYear}")
    }
    // 签名条件化：只有 keystore 真实存在时才签名，否则产出未签名 Release 包，
    // 让本地无密钥与 CI 无 secret 两种场景都能跑完 assembleRelease（签名由发布流程补）。
    // HOME 在 Windows 的 Gradle Daemon 里可能为空，回落到 user.home，
    // 否则会拼出 "app/null/.android/keystore.jks" 这种路径。
    val keystoreHome = System.getenv("HOME")?.takeIf { it.isNotBlank() }
        ?: System.getProperty("user.home")
    val releaseKeystore = File(keystoreHome, ".android/keystore.jks")
    val releaseStorePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    val releaseKeyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    val hasReleaseKeystore =
        releaseKeystore.exists() && releaseStorePassword != null && releaseKeyAlias != null

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = releaseKeystore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword =
                    System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: releaseStorePassword
            }
        }
    }

    splits {
        abi {
            isEnable = (gradle.startParameter.taskRequests.toString().contains("Release"))
            reset()
            include("arm64-v8a")
            isUniversalApk = false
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
            if (hasReleaseKeystore) signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher_new"

        }

        debug {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
            )
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher_debug"
        }
    }
    buildFeatures {
        buildConfig = true
        compose  =  true
    }
    androidResources {
        // 只打包应用自身支持的语言（默认繁中在无修饰符的 values/ 中，始终保留）。
        // Compose / Firebase / Play-Services 等依赖自带 80+ 语言，全量打包会白白多出 1~2MB。
        // 注：bundle.language.enableSplit 只影响 Play 商店的 AAB 动态分发，与 APK 直发无关。
        localeFilters += listOf("en", "ja", "zh-rCN", "zh-rTW")
        // 排除 mpv AAR 里的字幕回退字体 subfont.ttf（约 6MB，应用无外挂字幕功能）。
        // packaging.resources.excludes 管不到 assets，需用 aapt 的 ignoreAssetsPattern（'!' = 忽略匹配项）。
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~:!subfont.ttf"
    }
    bundle {
        language {
            // 应用内切换语言需要打包全部语言资源
            enableSplit = false
        }
    }
    packaging {
        jniLibs {
            // APK 内压缩 .so：显著减小下载体积（代价是安装时解压、磁盘占用略增）
            useLegacyPackaging = true
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    lint {
        disable += setOf("EnsureInitializerMetadata")
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all {
                it.systemProperties["robolectric.pixelCopyRenderMode"] = "hardware"
            }
        }
    }
    namespace = "com.yenaly.han1meviewer"
}

roborazzi {
    // Gradle 9 下为每个任务分配独立输出目录，避免共享输入目录报错
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    separateOutputDirs.set(true)
}

kotlin {
    compilerOptions {
        jvmTarget.value(JvmTarget.JVM_21)
        freeCompilerArgs.addAll(
            "-opt-in=kotlin.RequiresOptIn",
            "-jvm-default=enable"
        )
    }
}

// Hilt Gradle 插件的聚合任务还不认识 KSP 2.x 的任务类，关闭后仅失去增量聚合，不影响功能
hilt {
    enableAggregatingTask = false
}


androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters.find {
                it.filterType == com.android.build.api.variant.FilterConfiguration.FilterType.ABI
            }?.identifier
            val abiSuffix = if (abi.isNullOrBlank()) "" else "-$abi"
            val apkName = "Han1meViewer-v${output.versionName.get()}${abiSuffix}.apk"
            (output as VariantOutputImpl).outputFileName = apkName
        }
    }
}

// Material 3 已从本项目退场，但仍有两个第三方制品会把它拖回运行时类路径：
// - Miuix 声明了 org.jetbrains.compose.material3:material3-window-size-class，而运行期
//   仅使用 androidx.window.core.layout.WindowSizeClass，无 Compose Material3 引用；
// - compose ui-tooling（仅 debug，供 @Preview 使用）为实现 M3 组件检查而声明 androidx.compose.material3。
// 两者在本项目里都不参与运行，因此在全配置依赖解析层排除两个 material3 组，
// 确保 debugRuntimeClasspath 与 releaseRuntimeClasspath 均 0 命中。
configurations.configureEach {
    exclude(group = "androidx.compose.material3")
    exclude(group = "org.jetbrains.compose.material3")
}

dependencies {
    constraints {
        implementation("com.google.errorprone:error_prone_annotations:2.36.0") {
            because("对齐运行时与 androidTest(espresso-core 3.7.0) 依赖版本，消除 AGP 一致性解析 {strictly 2.28.0} 冲突")
        }
    }

    implementation(libs.appcompat)
    // 仅使用 WindowSizeClass 的断点常量（androidx.window.core.layout），
    // 无需完整的 window / window-java 库
    implementation(libs.androidx.window.core)
    implementation(libs.aboutlibraries.core)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.material.icons.extended)

    // android related

    implementation(libs.bundles.android.base)
    implementation(libs.bundles.android.jetpack)

    //compose

    implementation(platform(libs.compose.compose.bom))
    implementation(libs.compose.ui.graphics)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui.ui.tooling.preview)
    implementation(libs.androidx.ui)
    androidTestImplementation(platform(libs.compose.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.compose.ui.ui.tooling)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    // NavDisplay 预测性返回事件分发（PredictiveBackSanitizer 直接使用其 API）
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.aboutlibraries.compose.core)
    implementation(libs.compose.avatar.cropper)

    // 双主题 UI 库：HyperOS（Miuix）+ ColorOS（COUI-Kit）
    implementation(libs.miuix.ui)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.material)
    implementation(libs.coui)

    // datetime

    implementation(libs.datetime)

    // parse

    implementation(libs.serialization.json)
    implementation(libs.jsoup)

    // network

    implementation(libs.retrofit)
    implementation(libs.converter.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.dns.over.https)

    // (图片加载统一使用 coil3，见 compose 依赖)
    // video

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    // mpv 精简版（ffmpeg n7.1.1 + mpv v0.42.0 按需裁剪，四架构，
    implementation(files("libs/mpv-android-lite-0.1.7.aar"))

    // firebase

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.config)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation(libs.firebase.database)
    ksp(libs.room.compiler)

    // DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.konsist)
    androidTestImplementation(libs.test.junit)
    implementation(libs.androidx.cardview)
    implementation(libs.crashx) {
        // CrashX 崩溃页只使用 AppCompat + CardView，Material Components 是其未使用的传递依赖。
        exclude(group = "com.google.android.material", module = "material")
    }
    // debugImplementation(libs.leak.canary)
}

/**
 * This function is used to check if a file exists and is a file.
 */
fun File.checkIfExists(): File? = if (exists() && isFile) this else null
