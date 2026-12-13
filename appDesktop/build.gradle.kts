import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlin.serialization)
    id("babymonitor.compose")
    id("babymonitor.detekt")
    id("babymonitor.git-version")
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain = getByName("desktopMain")
        desktopMain.dependencies {
            implementation(project(":appCommon"))
            implementation(project(":common"))
            implementation(project(":model"))
            implementation(project(":settings:model"))
            implementation(project(":presentation"))
            implementation(libs.koin.core)
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.material)
            // ProGuard needs this: optimizing Netty's optional log4j2 backend requires its whole class hierarchy even if it's not used.
            implementation(libs.log4j.api)
        }
    }
}

compose.desktop {
    application {
        mainClass = "org.vpilo.babymonitor.app.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("release/proguard-rules-desktop.pro"))
        }

        val appVersion = gitVersion.info.get()
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage, TargetFormat.Exe, TargetFormat.Dmg)
            modules("java.instrument", "java.management", "java.naming", "jdk.jfr", "jdk.unsupported")

            // The AppImage packaging and its .desktop entry depend on the reverse-DNS launcher name.
            val isLinuxHost = providers.systemProperty("os.name").get().startsWith("Linux")
            packageName = if (isLinuxHost) "org.vpilo.babymonitor" else "Nanna Baby Monitor"
            packageVersion = appVersion.versionCore
            description = "Nanna Baby Monitor. Camera application to stream audio and video to and from Android and Desktop devices"
            copyright = "© 2026 Valerio Pilo. All rights reserved."
            licenseFile.set(rootProject.file("LICENSE"))

            linux {
                iconFile.set(project.file("icons/icon.png"))
                menuGroup = "video"
                appCategory = "VIDEO"
                debPackageVersion = appVersion.versionCore
                rpmLicenseType = "Affero GPL v3"
                rpmPackageVersion = appVersion.versionCore
            }

            windows {
                iconFile.set(project.file("icons/icon.ico"))
                menuGroup = "Video"
                perUserInstall = true
                exePackageVersion = appVersion.versionCore
                upgradeUuid = "cba25604-c6e8-4d3b-95ef-a5f535788623"
            }

            macOS {
                iconFile.set(project.file("icons/icon.icns"))
                bundleID = "org.vpilo.babymonitor"
                dockName = "Nanna Baby Monitor"
                appCategory = "public.app-category.video"
                dmgPackageVersion = appVersion.versionCore
                infoPlist {
                    extraKeysRawXml =
                        """
                        <key>NSCameraUsageDescription</key>
                        <string>The camera is streamed to the paired monitor devices.</string>
                        <key>NSMicrophoneUsageDescription</key>
                        <string>The microphone is streamed to the paired monitor devices.</string>
                        <key>NSLocalNetworkUsageDescription</key>
                        <string>The local network is used to find and connect to the other baby monitor devices.</string>
                        <key>NSBonjourServices</key>
                        <array>
                            <string>_babymonitor._tcp</string>
                        </array>
                        """.trimIndent()
                }
            }
        }
    }
}
