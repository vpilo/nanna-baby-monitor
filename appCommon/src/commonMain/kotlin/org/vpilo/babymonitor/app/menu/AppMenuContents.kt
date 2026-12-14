package org.vpilo.babymonitor.app.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Output
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import babymonitor.appcommon.generated.resources.Res
import babymonitor.appcommon.generated.resources.disconnect
import babymonitor.appcommon.generated.resources.high_quality
import babymonitor.appcommon.generated.resources.menu_change_role_description
import babymonitor.appcommon.generated.resources.menu_change_role_title
import babymonitor.appcommon.generated.resources.menu_disconnect_description
import babymonitor.appcommon.generated.resources.menu_disconnect_title
import babymonitor.appcommon.generated.resources.menu_paired_devices_description
import babymonitor.appcommon.generated.resources.menu_paired_devices_title
import babymonitor.appcommon.generated.resources.menu_quit_android
import babymonitor.appcommon.generated.resources.menu_quit_desktop
import babymonitor.appcommon.generated.resources.menu_report_issue_description
import babymonitor.appcommon.generated.resources.menu_report_issue_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.core.module.dsl.viewModelOf
import org.vpilo.babymonitor.app.navigation.Route
import org.vpilo.babymonitor.app.settings.KeepScreenOn
import org.vpilo.babymonitor.camera.model.settings.CameraResolution
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.camera.model.settings.SilenceDetectionThreshold
import org.vpilo.babymonitor.camera.presentation.LowLightBoostMenuItem
import org.vpilo.babymonitor.data.settings.AudioOutputRoute
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.network.model.settings.RelayHost
import org.vpilo.babymonitor.network.model.settings.RelayPassphrase
import org.vpilo.babymonitor.presentation.AppPreviewTheme
import org.vpilo.babymonitor.presentation.composables.MenuDivider
import org.vpilo.babymonitor.settings.model.PlatformAvailability
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.isSupportedOnCurrentPlatform
import org.vpilo.babymonitor.settings.model.settings.DeviceName
import org.vpilo.babymonitor.settings.presentation.composables.BaseMenuItem
import org.vpilo.babymonitor.settings.presentation.composables.MenuSettingEnumItem
import org.vpilo.babymonitor.settings.presentation.composables.MenuSettingItem
import org.vpilo.babymonitor.settings.presentation.composables.MenuSettingItemViewModel

@Composable
fun ColumnScope.AppMenuContents(
    currentRole: AppRole,
    isConnected: Boolean,
    onNavigateTo: (Route, popUpTo: Route?) -> Unit,
    onSendErrorReport: () -> Unit,
    onDisconnect: () -> Unit,
) {
    if (currentRole == AppRole.CLIENT && isConnected) {
        BaseMenuItem(
            imageVector = vectorResource(Res.drawable.disconnect),
            title = stringResource(Res.string.menu_disconnect_title),
            description = stringResource(Res.string.menu_disconnect_description),
            onClick = onDisconnect,
        )
    }

    BaseMenuItem(
        imageVector = Icons.Default.Devices,
        title = stringResource(Res.string.menu_paired_devices_title),
        description = stringResource(Res.string.menu_paired_devices_description),
        onClick = { onNavigateTo(Route.PairedDevices, null) },
    )

    MenuDivider()

    if (currentRole == AppRole.SERVER) {
        MenuSettingEnumItem(
            setting = Setting.CameraResolution,
            imageVector = vectorResource(Res.drawable.high_quality),
        )
        //the new option should fix up both client and server; the client needs to just have a connection to CameraInfo where it can send data to the server
        MenuSettingItem(
            setting = Setting.LowLightBoost,
            imageVector = Icons.Default.BrightnessMedium,
        )
        MenuSettingItem(
            setting = Setting.SilenceDetectionThreshold,
            imageVector = Icons.Default.NoiseAware,
        )
    } else if (currentRole == AppRole.CLIENT && isConnected) {
        LowLightBoostMenuItem(imageVector = Icons.Default.BrightnessMedium)
    }

    if (currentRole == AppRole.CLIENT) {
        if (PlatformAvailability.AndroidOnly.isSupportedOnCurrentPlatform) {
            MenuSettingEnumItem(
                setting = Setting.AudioOutputRoute,
                imageVector = Icons.Outlined.Output,
            )
        }
        MenuSettingItem(
            setting = Setting.KeepScreenOn,
            imageVector = Icons.Outlined.LocalCafe,
        )
    }

    MenuSettingItem(
        setting = Setting.DeviceName,
        imageVector = Icons.Default.Person,
    )

    MenuDivider()

    MenuSettingItem(
        setting = Setting.RelayHost,
        imageVector = Icons.Default.Cloud,
    )

    MenuSettingItem(
        setting = Setting.RelayPassphrase,
        imageVector = Icons.Default.Key,
    )

    MenuDivider()

    BaseMenuItem(
        imageVector = Icons.Default.BugReport,
        title = stringResource(Res.string.menu_report_issue_title),
        description = stringResource(Res.string.menu_report_issue_description),
        onClick = onSendErrorReport,
    )

    BaseMenuItem(
        imageVector = Icons.Default.SwapHoriz,
        title = stringResource(Res.string.menu_change_role_title),
        description = stringResource(Res.string.menu_change_role_description),
        onClick = { onNavigateTo(Route.RoleReset, null) },
    )

    MenuDivider()

    val quitLabel =
        when {
            PlatformAvailability.DesktopOnly.isSupportedOnCurrentPlatform -> Res.string.menu_quit_desktop
            PlatformAvailability.AndroidOnly.isSupportedOnCurrentPlatform -> Res.string.menu_quit_android
            else -> error("Unsupported platform")
        }
    BaseMenuItem(
        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
        title = stringResource(quitLabel),
        onClick = {
            onNavigateTo(Route.Quit, null)
        },
    )

    DebugMenu()
}

@Preview
@Composable
private fun AppMenuContentsServerPreview() =
    AppPreviewTheme(
        withModule = {
            viewModelOf(::MenuSettingItemViewModel)
        },
    ) {
        Column {
            AppMenuContents(
                currentRole = AppRole.SERVER,
                isConnected = true,
                onNavigateTo = { _, _ -> },
                onSendErrorReport = {},
                onDisconnect = {},
            )
        }
    }

@Preview
@Composable
private fun AppMenuContentsClientPreview() =
    AppPreviewTheme(
        withModule = {
            viewModelOf(::MenuSettingItemViewModel)
        },
    ) {
        Column {
            AppMenuContents(
                currentRole = AppRole.CLIENT,
                isConnected = true,
                onNavigateTo = { _, _ -> },
                onSendErrorReport = {},
                onDisconnect = {},
            )
        }
    }
