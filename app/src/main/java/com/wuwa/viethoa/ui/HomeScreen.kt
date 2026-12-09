package com.wuwa.viethoa.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.wuwa.viethoa.installer.FontOption
import com.wuwa.viethoa.installer.GameStatus
import com.wuwa.viethoa.installer.NameStyle
import com.wuwa.viethoa.installer.PatchInstaller
import com.wuwa.viethoa.ui.components.AppHeaderBar
import com.wuwa.viethoa.ui.components.ChisaBackdrop
import com.wuwa.viethoa.ui.components.rememberReduceMotion
import com.wuwa.viethoa.ui.screens.GuideScreen
import com.wuwa.viethoa.ui.screens.PatchScreen
import com.wuwa.viethoa.ui.theme.DangerText
import com.wuwa.viethoa.ui.theme.DarkBackground
import com.wuwa.viethoa.ui.theme.OutlineSubtle
import com.wuwa.viethoa.ui.theme.PrimaryMint
import com.wuwa.viethoa.ui.theme.SurfaceElevated
import com.wuwa.viethoa.ui.theme.TextMuted
import com.wuwa.viethoa.ui.theme.TextPrimary
import com.wuwa.viethoa.ui.theme.TextSecondary
import com.wuwa.viethoa.ui.theme.WuWaVietHoaTheme
import kotlinx.coroutines.launch

enum class AppNavTab {
    VIET_HOA,
    INFO_GUIDE
}

@Composable
fun HomeScreen(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    appVersion: String = "3.7.x",
    onRequestShizuku: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val reduceMotion = rememberReduceMotion()

    var currentTab by remember { mutableStateOf(AppNavTab.VIET_HOA) }
    var selectedNameStyle by remember { mutableStateOf(NameStyle.ENGLISH) }
    var selectedFont by remember { mutableStateOf(FontOption.BE_VIETNAM_PRO) }
    var fontScalePercent by remember { mutableIntStateOf(110) }
    var selectedLocalPakUri by remember { mutableStateOf<Uri?>(null) }
    var selectedLocalPakName by remember { mutableStateOf<String?>(null) }

    val pakPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedLocalPakUri = uri
            selectedLocalPakName = resolveDisplayName(context, uri)
        }
    }

    var isOperating by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableStateOf(-1f) }
    var statusLog by remember { mutableStateOf("") }
    var hasStatusUpdate by remember { mutableStateOf(false) }

    var isCleanView by remember { mutableStateOf(false) }
    var showUninstallConfirm by remember { mutableStateOf(false) }

    if (showUninstallConfirm) {
        AlertDialog(
            onDismissRequest = { showUninstallConfirm = false },
            containerColor = SurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Gỡ bỏ Việt Hóa?",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "Thao tác này sẽ xóa gói bản dịch khỏi thư mục game và đưa giao diện về tiếng Anh gốc.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showUninstallConfirm = false
                        isOperating = true
                        hasStatusUpdate = true
                        progressPercent = -1f
                        statusLog = "Đang gỡ bỏ bản Việt Hóa..."
                        coroutineScope.launch {
                            val ok = PatchInstaller.uninstallPatch(context) { status, percent ->
                                statusLog = status
                                progressPercent = percent
                            }
                            isOperating = false
                            onRefreshStatus()
                            snackbarHostState.showSnackbar(
                                if (ok) "Đã gỡ bỏ Việt Hóa về bản gốc." else "Gỡ bỏ chưa hoàn tất, hãy kiểm tra thông báo."
                            )
                        }
                    }
                ) {
                    Text(
                        text = "Gỡ bỏ",
                        style = MaterialTheme.typography.labelLarge,
                        color = DangerText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showUninstallConfirm = false }) {
                    Text(
                        text = "Hủy",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ChisaBackdrop(showParticles = !reduceMotion)

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AppHeaderBar(
                    isShizukuGranted = isShizukuGranted,
                    showViewToggle = currentTab == AppNavTab.VIET_HOA,
                    isCleanView = isCleanView,
                    onToggleView = { isCleanView = !isCleanView }
                )
            },
            bottomBar = {
                AppBottomNavBar(
                    currentTab = currentTab,
                    onTabSelect = { currentTab = it }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    AppNavTab.VIET_HOA -> {
                        PatchScreen(
                            isShizukuGranted = isShizukuGranted,
                            gameStatus = gameStatus,
                            selectedNameStyle = selectedNameStyle,
                            onNameStyleChange = { selectedNameStyle = it },
                            selectedFont = selectedFont,
                            onFontChange = { selectedFont = it },
                            fontScalePercent = fontScalePercent,
                            onFontScaleChange = { fontScalePercent = it },
                            selectedLocalPakName = selectedLocalPakName,
                            onPickLocalPak = { pakPickerLauncher.launch(arrayOf("*/*")) },
                            onClearLocalPak = {
                                selectedLocalPakUri = null
                                selectedLocalPakName = null
                            },
                            isOperating = isOperating,
                            progressPercent = progressPercent,
                            statusLog = statusLog,
                            hasStatusUpdate = hasStatusUpdate,
                            isCleanView = isCleanView,
                            onRequestShizuku = onRequestShizuku,
                            onRefreshStatus = onRefreshStatus,
                            onInstallClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                isOperating = true
                                hasStatusUpdate = true
                                progressPercent = 0f
                                statusLog = "Bắt đầu quy trình nạp bản dịch..."
                                coroutineScope.launch {
                                    val ok = PatchInstaller.installPatch(
                                        context = context,
                                        nameStyle = selectedNameStyle,
                                        fontOption = selectedFont,
                                        fontScale = fontScalePercent / 100f,
                                        localPakUri = selectedLocalPakUri
                                    ) { status, percent ->
                                        statusLog = status
                                        progressPercent = percent
                                    }
                                    isOperating = false
                                    onRefreshStatus()
                                    snackbarHostState.showSnackbar(
                                        if (ok) "Đã cài đặt Việt Hóa thành công." else "Cài đặt thất bại, hãy kiểm tra trạng thái bên dưới."
                                    )
                                }
                            },
                            onUninstallRequest = { showUninstallConfirm = true }
                        )
                    }

                    AppNavTab.INFO_GUIDE -> {
                        GuideScreen(appVersion = appVersion)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppBottomNavBar(
    currentTab: AppNavTab,
    onTabSelect: (AppNavTab) -> Unit
) {
    Column {
        HorizontalDivider(color = OutlineSubtle)
        NavigationBar(
            containerColor = DarkBackground.copy(alpha = 0.94f),
            contentColor = TextPrimary
        ) {
            NavigationBarItem(
                selected = currentTab == AppNavTab.VIET_HOA,
                onClick = { onTabSelect(AppNavTab.VIET_HOA) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = "Việt Hóa",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryMint,
                    selectedTextColor = PrimaryMint,
                    indicatorColor = PrimaryMint.copy(alpha = 0.16f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
            NavigationBarItem(
                selected = currentTab == AppNavTab.INFO_GUIDE,
                onClick = { onTabSelect(AppNavTab.INFO_GUIDE) },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = "Hướng Dẫn",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryMint,
                    selectedTextColor = PrimaryMint,
                    indicatorColor = PrimaryMint.copy(alpha = 0.16f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1 && cursor.moveToFirst()) {
                val name = cursor.getString(idx)
                if (!name.isNullOrBlank()) return name
            }
        }
    } catch (_: Exception) {
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "custom_patch.pak"
}

@Preview(name = "Tab Việt Hóa", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenPreview() {
    WuWaVietHoaTheme {
        HomeScreen(
            isShizukuGranted = true,
            gameStatus = GameStatus(
                isInstalled = true,
                hasDownloadedData = true,
                basePath = "/storage/emulated/0/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client",
                isPatched = true,
                detectedVersion = "3.8.0"
            ),
            onRequestShizuku = {},
            onRefreshStatus = {}
        )
    }
}

@Preview(name = "Tab Hướng Dẫn", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun GuideScreenPreview() {
    WuWaVietHoaTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            ChisaBackdrop(showParticles = false)
            GuideScreen(appVersion = "3.7.x")
        }
    }
}
