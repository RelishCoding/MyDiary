pluginManagement {
    repositories {
        // 阿里云镜像（国内加速）。GitHub Actions 会注入 CI=true，海外 runner 访问阿里云不稳定，
        // 插件解析会整体失败（报 Plugin was not found），所以 CI 上跳过，只用下面的官方仓库
        if (System.getenv("CI") == null) {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
            maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        }
        // 官方仓库（兜底）
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 同上：CI 上不用阿里云镜像
        if (System.getenv("CI") == null) {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
        }
        // 官方仓库（兜底）
        google()
        mavenCentral()
    }
}

rootProject.name = "MyDiary"
include(":app")
