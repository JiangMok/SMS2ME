plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.lombok)
}

android {
    namespace = "com.s2m.activity"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.s2m.activity"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        // 处理 META-INF 冲突
        excludes += "/META-INF/{AL2.0,LGPL2.1}"
        excludes += "META-INF/NOTICE.md"
        excludes += "META-INF/LICENSE.md"
        excludes += "META-INF/gradle/incremental.annotation.processors"
    }

    buildFeatures {
        viewBinding = true
    }
}

configurations.all {
    // 强制使用统一版本并排除冲突依赖
    resolutionStrategy {
        force(libs.annotation.get())
        exclude(group = "com.intellij", module = "annotations")
    }
}

dependencies {
    // 基础依赖
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // 架构组件
    implementation(libs.work.runtime)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)

    // 测试
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // 邮件库
    implementation(libs.jmail)

    // Room 数据库
    implementation(libs.roomruntime)
    annotationProcessor(libs.roomcompiler)  // 修正为 annotationProcessor
    implementation(libs.roomktx)

    // Lombok
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    // Lombok
    compileOnly(libs.lombok)

    // 注解库
    implementation(libs.annotation) {
        exclude(group = "com.intellij", module = "annotations")
    }
}