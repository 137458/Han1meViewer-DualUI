plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    // 与 :app 保持一致的编译目标（compile.sdk 可能是 "37.2" 这类次要版本）
    val compileSdkSpec = property("compile.sdk").toString()
    compileSdk = compileSdkSpec.substringBefore('.').toIntOrNull()
    compileSdkMinor = compileSdkSpec.substringAfter('.', "0").toIntOrNull()

    namespace = "com.yenaly.han1meviewer.baselineprofile"

    defaultConfig {
        minSdk = property("min.sdk").toString().toIntOrNull()
        targetSdk = property("target.sdk").toString().toIntOrNull()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 为 :app 生成配置文件
    targetProjectPath = ":app"

    // Macrobenchmark 需要自定义基线 profile 收集逻辑自行启动目标应用
    experimentalProperties["android.experimental.self-instrumenting"] = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(libs.test.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

baselineProfile {
    // 使用已连接的真机（官方要求 API 33+，无需 root）
    useConnectedDevices = true
}
