plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "cn.superh2.superh2_longer_sp1_tester"
    compileSdk = 36

    defaultConfig {
        applicationId = "cn.superh2.superh2_longer_sp1_tester"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("libs")
        }
    }

    buildFeatures {
        viewBinding = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    // AndroidX & UI
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    // Test
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    // 字符串处理库
    implementation(libs.apache.commons)
    // fastjson库
    implementation(libs.alibaba.fastjson)
    implementation(libs.kotlin.reflect)
    // 权限请求库
    implementation(libs.easypermissions)
    // 弹出框库
    implementation(libs.basepopup)
    // log库
    implementation(files("libs/log4j-1.2.17.jar"))
    implementation(files("libs/android-logging-log4j-1.0.3.jar"))
    // 加盐PBKDF2哈希密码库
    implementation(libs.pbkdf2)
    // 协程库
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    // 串口库
    implementation(files("libs/mcSerialPort.aar"))
    implementation(files("libs/d2xx.jar"))
}