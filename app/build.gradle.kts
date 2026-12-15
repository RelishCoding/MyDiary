plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.mydiary"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mydiary"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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

    kotlinOptions {
        jvmTarget = "17"
        // 全局允许使用实验性 API（FlowRow、DatePicker 等）
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi"
        )
    }

    buildFeatures {
        compose = true
        // 导出 JSON 备份时需要写入 BuildConfig.VERSION_NAME
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // 把导出的 Room schema 放进 androidTest assets，后续可用 MigrationTestHelper 校验迁移
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    // 静态检查（P4-8）。默认只出 HTML，加上 XML 便于统计与在 CI 里留存
    lint {
        // 定向忽略个别检查项，见 lint.xml 里的说明
        lintConfig = file("lint.xml")
        xmlReport = true
        htmlReport = true
        // 只有 error 级别会中断构建；新增警告先记在清单里，逐步清理
        warningsAsErrors = false
        abortOnError = true
    }
}

// Room schema 导出目录：每次修改实体后重新构建会生成 schemas/<version>.json，需随代码一起提交
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // DocumentFile (for export)
    implementation(libs.androidx.documentfile)

    // Material (for XML themes)
    implementation(libs.material)

    // 单元测试（纯 JVM，不需要设备；源码在 app/src/test）
    testImplementation(libs.junit)
    // android.jar 里的 org.json 是抛异常的桩实现，解析备份的逻辑必须在真实实现上测
    testImplementation(libs.json)
}
