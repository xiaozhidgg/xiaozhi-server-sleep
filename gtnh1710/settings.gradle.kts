pluginManagement {
    repositories {
        // 本地预热仓库：GTNH nexus 上的大构件（如 retrofuturagradle 48MB）直连极慢，预先放到 _localrepo 供解析。
        maven {
            name = "LocalPreload"
            url = file("D:/桌面/xiaozhi mod/xiaozhi server sleep/_localrepo").toURI()
            metadataSources {
                artifact()
                gradleMetadata()
                mavenPom()
            }
        }
        maven {
            // RetroFuturaGradle
            name = "GTNH Maven"
            url = uri("https://nexus.gtnewhorizons.com/repository/public/")
            mavenContent {
                includeGroup("com.gtnewhorizons")
                includeGroupByRegex("com\\.gtnewhorizons\\..+")
            }
        }
        gradlePluginPortal()
        mavenCentral()
        mavenLocal()
    }
}

plugins {
    id("com.gtnewhorizons.gtnhsettingsconvention") version("2.0.33")
}
