package com.wuwa.viethoa.ui

import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwa.viethoa.R
import com.wuwa.viethoa.installer.FontOption
import com.wuwa.viethoa.installer.GameDetector
import com.wuwa.viethoa.installer.GameStatus
import com.wuwa.viethoa.installer.NameStyle
import com.wuwa.viethoa.installer.PatchInstaller
import com.wuwa.viethoa.ui.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val AccentCyan = Color(0xFF38BDF8)

enum class AppNavTab {
    VIET_HOA,
    MOD_SKIN,
    INFO_GUIDE
}

@Composable
fun HomeScreen(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    onRequestShizuku: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppNavTab.VIET_HOA) }
    var selectedNameStyle by remember { mutableStateOf(NameStyle.ENGLISH) }
    var selectedFont by remember { mutableStateOf(FontOption.BE_VIETNAM_PRO) }
    var fontScalePercent by remember { mutableIntStateOf(110) }
    var isOperating by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableStateOf(-1f) }
    var consoleLogs by remember { mutableStateOf("Hệ thống sẵn sàng. Nhấn [Cài Đặt / Cập Nhật] để bắt đầu.") }

    var isCleanView by remember { mutableStateOf(false) }
    var showConfigSection by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // 1. Fallback Background Image
        Image(
            painter = painterResource(id = R.drawable.bg_character),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center
        )

        // 2. Animated Looping Video Background (Chisa Sakura Petals)
        LoopingVideoBackground(modifier = Modifier.fillMaxSize())

        // 2. Cinematic Gradient Overlay (Translucent so live video background shines through liquid glass)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66080A0F), // status bar top shadow
                            Color(0x05080A0F), // crystal clear in center
                            Color(0x18080A0F),
                            Color(0x35080A0F), // soft ~20% tint
                            Color(0x48080A0F)  // soft ~28% tint at bottom
                        )
                    )
                )
        )

        // 3. Motion particles
        CyberParticlesMotion(modifier = Modifier.fillMaxSize())

        // 4. Content Area
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Header Bar
            AppHeaderBar(
                isShizukuGranted = isShizukuGranted,
                isCleanView = isCleanView,
                onToggleView = { isCleanView = !isCleanView }
            )

            // Audio Sync Indicator (only on Tab 1)
            if (currentTab == AppNavTab.VIET_HOA) {
                AudioWaveIndicator(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            // Main Body: Tab 1 vs Tab 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentTab) {
                    AppNavTab.VIET_HOA -> {
                        // TRANG 1: Trang chủ tính năng Việt Hóa
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(
                                modifier = Modifier
                                    .weight(if (isCleanView) 1f else 0.15f)
                                    .animateContentSize()
                            )

                            // Liquid Glass Sheet Menu (~60% Opacity)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x991A2538), // 60% liquid glass
                                                Color(0x850E1624), // 52% translucent
                                                Color(0x99080C14)  // 60% base
                                            )
                                        )
                                    )
                                    .border(
                                        BorderStroke(
                                            1.5.dp,
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xB3FFFFFF), // specular top reflection
                                                    Color(0x4D00F5D4), // liquid mint refraction
                                                    Color(0x20FFFFFF)
                                                )
                                            )
                                        ),
                                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                                    )
                                    .padding(16.dp)
                                    .animateContentSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (!isCleanView) Modifier.verticalScroll(rememberScrollState())
                                            else Modifier
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Liquid Glass Drag Handle & Specular Shine
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .width(42.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0x66FFFFFF), Color(0xCC00F5D4), Color(0x66FFFFFF))
                                                )
                                            )
                                    )

                                    // Cài đặt CTA
                                    InstallCtaButton(
                                        isOperating = isOperating,
                                        enabled = isShizukuGranted && gameStatus.isInstalled && !isOperating,
                                        onClick = {
                                            isOperating = true
                                            progressPercent = 0f
                                            consoleLogs = "Bắt đầu quy trình nạp bản dịch..."
                                            coroutineScope.launch {
                                                PatchInstaller.installPatch(
                                                    context = context,
                                                    nameStyle = selectedNameStyle,
                                                    fontOption = selectedFont,
                                                    fontScale = fontScalePercent / 100f
                                                ) { status, percent ->
                                                    consoleLogs = status
                                                    progressPercent = percent
                                                }
                                                isOperating = false
                                                onRefreshStatus()
                                            }
                                        }
                                    )

                                    // Khởi động Wuthering Waves
                                    if (gameStatus.isPatched && !isOperating) {
                                        LaunchGameButton(context = context)
                                    }

                                    // Cấu hình tóm tắt
                                    ConfigSummaryCard(
                                        selectedNameStyle = selectedNameStyle,
                                        selectedFont = selectedFont,
                                        fontScalePercent = fontScalePercent,
                                        expanded = showConfigSection,
                                        onToggleExpand = { showConfigSection = !showConfigSection }
                                    )

                                    // Cấu hình chi tiết
                                    AnimatedVisibility(visible = showConfigSection && !isCleanView) {
                                        DetailedConfigCard(
                                            selectedNameStyle = selectedNameStyle,
                                            onNameStyleChange = { selectedNameStyle = it },
                                            selectedFont = selectedFont,
                                            onFontChange = { selectedFont = it },
                                            fontScalePercent = fontScalePercent,
                                            onFontScaleChange = { fontScalePercent = it },
                                            enabled = !isOperating
                                        )
                                    }

                                    if (!isCleanView) {
                                        SystemStatusCards(
                                            isShizukuGranted = isShizukuGranted,
                                            gameStatus = gameStatus,
                                            onRequestShizuku = onRequestShizuku
                                        )

                                        ConsoleTerminalCard(
                                            log = consoleLogs,
                                            progress = progressPercent,
                                            isOperating = isOperating
                                        )

                                        OutlinedButton(
                                            onClick = {
                                                isOperating = true
                                                consoleLogs = "Đang gỡ bỏ bản Việt Hóa..."
                                                coroutineScope.launch {
                                                    PatchInstaller.uninstallPatch(context) { status, percent ->
                                                        consoleLogs = status
                                                        progressPercent = percent
                                                    }
                                                    isOperating = false
                                                    onRefreshStatus()
                                                }
                                            },
                                            enabled = isShizukuGranted && gameStatus.isPatched && !isOperating,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Gỡ Bỏ Việt Hóa (Về Bản Gốc)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AppNavTab.MOD_SKIN -> {
                        // TRANG 2: Cài Đặt & Quản Lý Mod Game, Skin Nhân Vật
                        ModSkinScreen(
                            isShizukuGranted = isShizukuGranted,
                            gameStatus = gameStatus,
                            onRequestShizuku = onRequestShizuku,
                            onRefreshStatus = onRefreshStatus
                        )
                    }

                    AppNavTab.INFO_GUIDE -> {
                        // TRANG 3: Thông Báo, Hướng Dẫn & Thông Tin Người Phát Triển
                        InfoAndGuideScreen()
                    }
                }
            }

            // Bottom Navigation Bar
            AppBottomNavBar(
                currentTab = currentTab,
                onTabSelect = { currentTab = it }
            )
        }
    }
}

private fun copyUriToTempFile(context: Context, uri: Uri): File? {
    return try {
        val contentResolver = context.contentResolver
        var fileName = "mod_${System.currentTimeMillis()}.pak"
        contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                val queriedName = cursor.getString(nameIndex)
                if (!queriedName.isNullOrBlank()) {
                    fileName = queriedName
                }
            }
        }
        val tempFile = File(context.cacheDir, fileName)
        contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }
        tempFile
    } catch (_: Exception) {
        null
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
}

@Composable
fun ModSkinScreen(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    onRequestShizuku: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isOperating by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableFloatStateOf(-1f) }
    var consoleLogs by remember { mutableStateOf("Sẵn sàng quản lý Mod & Skin. Chọn tệp .pak để bắt đầu.") }
    var isCSharpEnvDisabled by remember { mutableStateOf(true) }

    var installedMods by remember { mutableStateOf<List<com.wuwa.viethoa.installer.InstalledModItem>>(emptyList()) }
    var conflicts by remember { mutableStateOf<List<com.wuwa.viethoa.installer.ModConflict>>(emptyList()) }
    var isLoadingMods by remember { mutableStateOf(false) }

    fun reloadInstalledMods() {
        if (!isShizukuGranted) return
        coroutineScope.launch {
            isLoadingMods = true
            val all = PatchInstaller.getAllInstalledMods()
            installedMods = all
            conflicts = PatchInstaller.detectModConflicts(all)
            isCSharpEnvDisabled = PatchInstaller.isCSharpEnvDisabled()
            isLoadingMods = false
        }
    }

    LaunchedEffect(isShizukuGranted, gameStatus.isInstalled) {
        if (isShizukuGranted) {
            reloadInstalledMods()
        }
    }

    // Launcher chọn tệp Mod .pak
    val modPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isOperating = true
            progressPercent = -1f
            consoleLogs = "Đang đọc tệp Mod đã chọn..."
            coroutineScope.launch {
                val tempFile = copyUriToTempFile(context, uri)
                if (tempFile != null && tempFile.exists()) {
                    consoleLogs = "Đang nạp Mod [${tempFile.name}] vào game..."
                    PatchInstaller.installModOrSkin(tempFile, isSkin = false) { status, percent ->
                        consoleLogs = status
                        progressPercent = percent
                    }
                    tempFile.delete()
                    reloadInstalledMods()
                } else {
                    consoleLogs = "Lỗi: Không thể sao chép tệp Mod đã chọn."
                }
                isOperating = false
                onRefreshStatus()
            }
        }
    }

    // Launcher chọn tệp Skin .pak
    val skinPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isOperating = true
            progressPercent = -1f
            consoleLogs = "Đang đọc tệp Skin đã chọn..."
            coroutineScope.launch {
                val tempFile = copyUriToTempFile(context, uri)
                if (tempFile != null && tempFile.exists()) {
                    consoleLogs = "Đang nạp Skin [${tempFile.name}] vào game..."
                    PatchInstaller.installModOrSkin(tempFile, isSkin = true) { status, percent ->
                        consoleLogs = status
                        progressPercent = percent
                    }
                    tempFile.delete()
                    reloadInstalledMods()
                } else {
                    consoleLogs = "Lỗi: Không thể sao chép tệp Skin đã chọn."
                }
                isOperating = false
                onRefreshStatus()
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        if (!isShizukuGranted) {
            SystemStatusCards(
                isShizukuGranted = isShizukuGranted,
                gameStatus = gameStatus,
                onRequestShizuku = onRequestShizuku
            )
        }

        // Khối Cảnh Báo Xung Đột Tài Nguyên (Nếu có)
        if (conflicts.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x33EF4444))
                    .border(BorderStroke(1.5.dp, Color(0xFFEF4444)), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                        Text(
                            text = "PHÁT HIỆN ${conflicts.size} ĐIỂM XUNG ĐỘT TÀI NGUYÊN",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DangerRed
                        )
                    }

                    conflicts.forEach { conflict ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x44000000))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Mục tiêu: ${conflict.targetName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryGold
                            )
                            Text(
                                text = "Các file trùng lặp: ${conflict.conflictingMods.joinToString(" ⚡ ")}",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                            Text(
                                text = conflict.description,
                                fontSize = 10.5.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }
        }

        // Khối 1: Cài đặt Mod Game
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, PrimaryMint.copy(alpha = 0.4f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryMint.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Extension, contentDescription = null, tint = PrimaryMint, modifier = Modifier.size(18.dp))
                        }
                        Text("1. MOD GAME & TÍNH NĂNG", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PrimaryMint)
                    }
                    Text(
                        text = "HOTPATCH MOUNT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier
                            .background(PrimaryMint, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "Cài đặt các gói Mod script, tối ưu camera, đồ họa hoặc tính năng (.pak). Tự động nạp vào MountMod.txt & ~mods.",
                    fontSize = 11.5.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { modPickerLauncher.launch(arrayOf("*/*")) },
                        enabled = isShizukuGranted && gameStatus.isInstalled && !isOperating,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryMint, contentColor = Color(0xFF081018))
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cài Mod (.pak)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            isOperating = true
                            progressPercent = -1f
                            consoleLogs = "Đang gỡ bỏ Mod..."
                            coroutineScope.launch {
                                PatchInstaller.uninstallMods(isSkin = false) { status, percent ->
                                    consoleLogs = status
                                    progressPercent = percent
                                }
                                reloadInstalledMods()
                                isOperating = false
                                onRefreshStatus()
                            }
                        },
                        enabled = isShizukuGranted && !isOperating,
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gỡ Hết Mod", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Khối 2: Cài đặt Skin Nhân Vật
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, PrimaryGold.copy(alpha = 0.4f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryGold.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = PrimaryGold, modifier = Modifier.size(18.dp))
                        }
                        Text("2. MOD SKIN NHÂN VẬT", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PrimaryGold)
                    }
                    Text(
                        text = "CUSTOM MODEL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier
                            .background(PrimaryGold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "Thay đổi trang phục, hiệu ứng kỹ năng hoặc ngoại hình nhân vật (.pak). Tự động nạp vào MountSkin.txt & ~mods.",
                    fontSize = 11.5.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { skinPickerLauncher.launch(arrayOf("*/*")) },
                        enabled = isShizukuGranted && gameStatus.isInstalled && !isOperating,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold, contentColor = Color(0xFF081018))
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cài Skin (.pak)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            isOperating = true
                            progressPercent = -1f
                            consoleLogs = "Đang gỡ bỏ Skin..."
                            coroutineScope.launch {
                                PatchInstaller.uninstallMods(isSkin = true) { status, percent ->
                                    consoleLogs = status
                                    progressPercent = percent
                                }
                                reloadInstalledMods()
                                isOperating = false
                                onRefreshStatus()
                            }
                        },
                        enabled = isShizukuGranted && !isOperating,
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gỡ Hết Skin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Khối 3: Quản lý danh sách chi tiết Mod & Skin đang hoạt động
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, PrimaryMint.copy(alpha = 0.4f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryMint.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, tint = PrimaryMint, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "3. DANH SÁCH MOD & SKIN (${installedMods.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PrimaryMint
                        )
                    }

                    IconButton(
                        onClick = { reloadInstalledMods() },
                        enabled = isShizukuGranted && !isOperating,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Làm mới",
                            tint = if (isShizukuGranted) PrimaryMint else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (installedMods.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x33000000))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLoadingMods) "Đang đọc danh sách Mount..." else "Chưa có file Mod hoặc Skin nào được nạp.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        installedMods.forEach { modItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x440B111A))
                                    .border(
                                        BorderStroke(
                                            0.8.dp,
                                            if (modItem.isSkin) PrimaryGold.copy(alpha = 0.35f) else PrimaryMint.copy(alpha = 0.35f)
                                        ),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (modItem.isSkin) PrimaryGold.copy(alpha = 0.15f)
                                                else PrimaryMint.copy(alpha = 0.15f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (modItem.isSkin) Icons.Default.Palette else Icons.Default.Extension,
                                            contentDescription = null,
                                            tint = if (modItem.isSkin) PrimaryGold else PrimaryMint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = modItem.fileName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (modItem.isSkin) "SKIN" else "MOD",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.Black,
                                                modifier = Modifier
                                                    .background(
                                                        if (modItem.isSkin) PrimaryGold else PrimaryMint,
                                                        RoundedCornerShape(4.dp)
                                                    )
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }

                                        Text(
                                            text = "${formatFileSize(modItem.sizeBytes)} • SHA1: ${modItem.sha1.take(8)}",
                                            fontSize = 10.5.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        isOperating = true
                                        progressPercent = -1f
                                        consoleLogs = "Đang gỡ bỏ [${modItem.fileName}]..."
                                        coroutineScope.launch {
                                            PatchInstaller.uninstallSingleMod(modItem) { status ->
                                                consoleLogs = status
                                            }
                                            reloadInstalledMods()
                                            isOperating = false
                                            onRefreshStatus()
                                        }
                                    },
                                    enabled = isShizukuGranted && !isOperating,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Gỡ bỏ mod",
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Khối 4: Cấu hình Kuro Engine & C# Runtime Bypass
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, Color(0x33FFFFFF)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x22FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text("4. CẤU HÌNH KURO ENGINE (ENGINE.INI)", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33000000))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tắt Kuro C# Scripting (Bypass chặn mod)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Kuro.Script.EnableCSharpEnv=0 trong Engine.ini", fontSize = 10.5.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = isCSharpEnvDisabled,
                        onCheckedChange = { checked ->
                            isCSharpEnvDisabled = checked
                            coroutineScope.launch {
                                PatchInstaller.toggleCSharpEnv(checked) { status ->
                                    consoleLogs = status
                                }
                            }
                        },
                        enabled = isShizukuGranted && !isOperating
                    )
                }
            }
        }

        // Khởi động Wuthering Waves
        if (gameStatus.isInstalled && !isOperating) {
            LaunchGameButton(context = context)
        }

        // Terminal Console Card
        ConsoleTerminalCard(
            log = consoleLogs,
            progress = progressPercent,
            isOperating = isOperating
        )
    }

    // Lớp phủ đen toàn vùng - Khóa toàn bộ tương tác
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF805080E))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // chặn toàn bộ thao tác chạm/click
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x99111827))
                .border(BorderStroke(1.2.dp, PrimaryGold.copy(alpha = 0.5f)), RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PrimaryGold.copy(alpha = 0.15f))
                    .border(BorderStroke(1.5.dp, PrimaryGold.copy(alpha = 0.6f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "Đang khóa",
                    tint = PrimaryGold,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "Chưa khả dụng, đang khóa",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Text(
                text = "Tính năng Mod & Skin đang được tạm khóa để tiếp tục tối ưu hóa và hoàn thiện độ tương thích. Vui lòng quay lại trong các bản cập nhật tiếp theo!",
                fontSize = 12.5.sp,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.widthIn(max = 280.dp)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(PrimaryGold.copy(alpha = 0.15f))
                    .border(BorderStroke(0.8.dp, PrimaryGold.copy(alpha = 0.5f)), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "🔒 TẠM KHÓA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGold
                )
            }
        }
    }
    }
}

@Composable
fun InfoAndGuideScreen() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Ô 1: THÔNG BÁO TỪ ADMIN
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, PrimaryGold.copy(alpha = 0.4f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryGold.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = PrimaryGold, modifier = Modifier.size(18.dp))
                        }
                        Text("1. THÔNG BÁO TỪ ADMIN", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PrimaryGold)
                    }
                    Text(
                        text = "MỚI NHẤT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier
                            .background(PrimaryGold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "Cập nhật Bản Dịch Tiếng Việt v3.7.x (Tương thích Wuthering Waves)",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Admin: ZDUONGZ • 04/11/2026",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x55000000))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("✨ Nội dung cập nhật:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryMint)
                    Text("• Cập nhật cốt truyện chính tuyến và sự kiện mới nhất.", fontSize = 11.5.sp, color = Color(0xFFCBD5E1))
                    Text("• Tối ưu font Lexend hiển thị sắc nét trên màn hình 120Hz.", fontSize = 11.5.sp, color = Color(0xFFCBD5E1))
                    Text("• Tốc độ nạp mod Shizuku siêu nhanh (chỉ 3 giây).", fontSize = 11.5.sp, color = Color(0xFFCBD5E1))

                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DangerRed.copy(alpha = 0.15f))
                            .border(BorderStroke(1.dp, DangerRed.copy(alpha = 0.3f)), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "⚠️ Lưu ý: Khi game cập nhật qua Play Store, vui lòng bấm 'Gỡ Bỏ Việt Hóa' trước khi cập nhật game để tránh lỗi xung đột.",
                            fontSize = 11.sp,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        }

        // Ô 2: HƯỚNG DẪN KHỞI ĐỘNG VÀ SỬ DỤNG APP
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(GlassSurface)
                .border(BorderStroke(1.dp, PrimaryMint.copy(alpha = 0.4f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryMint.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = PrimaryMint, modifier = Modifier.size(18.dp))
                        }
                        Text("2. HƯỚNG DẪN SỬ DỤNG", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PrimaryMint)
                    }
                    Text(
                        text = "4 BƯỚC",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryMint,
                        modifier = Modifier
                            .background(PrimaryMint.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                GuideStepRow(
                    stepNum = "1",
                    title = "Khởi động Shizuku trên điện thoại",
                    desc = "Mở app Shizuku → Bật Gỡ lỗi không dây (Wireless Debugging) trong Cài đặt nhà phát triển và ghép nối (Không cần Root)."
                )

                GuideStepRow(
                    stepNum = "2",
                    title = "Cấp quyền cho WuWa Việt Hóa Mobile",
                    desc = "Mở app này, nếu mục Shizuku báo 'Chưa cấp quyền', bấm nút Cấp quyền và chọn 'Cho phép luôn luôn'."
                )

                GuideStepRow(
                    stepNum = "3",
                    title = "Chọn cấu hình và bấm Cài Đặt",
                    desc = "Chọn kiểu tên (Tên Quốc Tế hoặc Hán Việt) và phông chữ, sau đó bấm nút CÀI ĐẶT / CẬP NHẬT VIỆT HÓA."
                )

                GuideStepRow(
                    stepNum = "4",
                    title = "Vào Game & Chọn Ngôn Ngữ English",
                    desc = "Mở Wuthering Waves → Cài đặt (Settings) → Ngôn ngữ (Language) → Chọn English để game hiển thị Tiếng Việt!"
                )
            }
        }

        // DƯỚI 2 Ô: PHẦN THÔNG TIN NGƯỜI PHÁT TRIỂN
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xE60A0D14))
                .border(BorderStroke(1.dp, Color(0x33FFFFFF)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x22FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Text("THÔNG TIN NGƯỜI PHÁT TRIỂN", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }

                DevInfoRow(label = "Trưởng dự án & Đóng gói:", value = "ngduong137 (ZDUONGZ)", valueColor = PrimaryMint)
                DevInfoRow(label = "Biên dịch & Thuật ngữ:", value = "WuWa VietHoa Team", valueColor = Color.White)
                DevInfoRow(label = "Cơ chế nạp Mod:", value = "Kuro Hotpatch Mount + UE4 (~mods)", valueColor = PrimaryGold)
                DevInfoRow(label = "Kho mã nguồn mở:", value = "github.com/ZDUONGZ/WuWa_VietHoa", valueColor = PrimaryMint)

                Spacer(modifier = Modifier.height(4.dp))
                // Các nút liên kết Mạng xã hội & GitHub
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Nút GitHub
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x2600F5D4))
                            .border(BorderStroke(1.dp, Color(0x6600F5D4)), RoundedCornerShape(10.dp))
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ZDUONGZ/WuWa_VietHoa"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Code,
                            contentDescription = null,
                            tint = PrimaryMint,
                            modifier = Modifier.size(15.dp)
                        )
                        Column {
                            Text("GitHub", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryMint)
                            Text("Releases", fontSize = 8.5.sp, color = TextSecondary)
                        }
                    }

                    // Nút Facebook
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x261877F2))
                            .border(BorderStroke(1.dp, Color(0x661877F2)), RoundedCornerShape(10.dp))
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/nguyen.ai.duon/"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(15.dp)
                        )
                        Column {
                            Text("Facebook", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF60A5FA))
                            Text("Hỗ trợ", fontSize = 8.5.sp, color = TextSecondary)
                        }
                    }

                    // Nút TikTok
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x26FE2C55))
                            .border(BorderStroke(1.dp, Color(0x66FE2C55)), RoundedCornerShape(10.dp))
                            .clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@ngduong.137"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(15.dp)
                        )
                        Column {
                            Text("TikTok", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E))
                            Text("Video HD", fontSize = 8.5.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                // Khối Ủng Hộ & Nhận Sự Hỗ Trợ
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x3300F5D4),
                                    Color(0x260E1524)
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x6600F5D4),
                                        Color(0x33FFFFFF)
                                    )
                                )
                            ),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ỦNG HỘ DỰ ÁN & NHẬN SỰ HỖ TRỢ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PrimaryMint
                        )
                    }

                    Text(
                        text = "Quét mã QR dưới đây để ủng hộ nhóm hoặc liên hệ để nhận sự hỗ trợ cài đặt trực tiếp:",
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 15.sp
                    )

                    // Ảnh mã QR
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(BorderStroke(1.5.dp, PrimaryMint), RoundedCornerShape(12.dp))
                            .padding(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.qr_support),
                            contentDescription = "Mã QR Hỗ Trợ & Ủng Hộ",
                            modifier = Modifier
                                .size(175.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Text(
                        text = "NGUYEN DAI DUONG · Nhận từ mọi ứng dụng ngân hàng / ví điện tử",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryMint
                    )

                    Text(
                        text = "Cảm ơn sự đồng hành và ủng hộ của bạn dành cho WuWa Việt Hóa Mobile ❤️",
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun GuideStepRow(stepNum: String, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33FFFFFF))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(PrimaryMint),
            contentAlignment = Alignment.Center
        ) {
            Text(stepNum, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF081018))
        }
        Column {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(desc, fontSize = 11.sp, color = TextSecondary, lineHeight = 15.sp)
        }
    }
}

@Composable
fun DevInfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(0.5.dp, Color(0x1AFFFFFF)))
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 11.5.sp, color = TextSecondary)
        Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
fun AppBottomNavBar(
    currentTab: AppNavTab,
    onTabSelect: (AppNavTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x99182334), // 60% liquid glass
                        Color(0x99090D15)  // 60% base
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0x22FFFFFF),
                            Color(0x8000F5D4),
                            Color(0x99FFFFFF),
                            Color(0x22FFFFFF)
                        )
                    )
                )
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple(AppNavTab.VIET_HOA, "Việt Hóa", Icons.Default.Translate),
                Triple(AppNavTab.MOD_SKIN, "Mod & Skin", Icons.Default.Extension),
                Triple(AppNavTab.INFO_GUIDE, "Hướng Dẫn", Icons.Default.Info)
            )

            tabs.forEach { (tab, title, icon) ->
                val isSelected = currentTab == tab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isSelected) Modifier
                                .background(Brush.horizontalGradient(listOf(Color(0x3300F5D4), Color(0x1800F5D4))))
                                .border(BorderStroke(1.dp, Color(0x6600F5D4)), RoundedCornerShape(14.dp))
                            else Modifier
                        )
                        .clickable { onTabSelect(tab) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (isSelected) PrimaryMint else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                        color = if (isSelected) PrimaryMint else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun AppHeaderBar(
    isShizukuGranted: Boolean,
    isCleanView: Boolean,
    onToggleView: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "App Icon",
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .border(BorderStroke(1.5.dp, Color(0x40FFFFFF)), RoundedCornerShape(11.dp))
                    .shadow(8.dp, RoundedCornerShape(11.dp))
            )

            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "v3.7.x",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black,
                        modifier = Modifier
                            .background(PrimaryGold, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                    Text(
                        text = if (isShizukuGranted) "SHIZUKU ACTIVE" else "SHIZUKU CHƯA CẤP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isShizukuGranted) SuccessGreen else DangerRed
                    )
                }
                Text(
                    text = "WuWa Việt Hóa Mobile",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        Button(
            onClick = onToggleView,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GlassSurface,
                contentColor = PrimaryMint
            ),
            border = BorderStroke(1.dp, PrimaryMint.copy(alpha = 0.4f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Icon(
                imageVector = if (isCleanView) Icons.Default.Dashboard else Icons.Default.Visibility,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isCleanView) "Mở Bảng" else "Toàn Cảnh",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AudioWaveIndicator(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "audioWave")
    val h1 by infiniteTransition.animateFloat(
        initialValue = 4f, targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "h1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 14f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "h2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 6f, targetValue = 18f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "h3"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x990E121B))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            modifier = Modifier.height(16.dp)
        ) {
            Box(modifier = Modifier.width(2.5.dp).height(h1.dp).background(PrimaryMint, CircleShape))
            Box(modifier = Modifier.width(2.5.dp).height(h2.dp).background(PrimaryMint, CircleShape))
            Box(modifier = Modifier.width(2.5.dp).height(h3.dp).background(PrimaryGold, CircleShape))
        }
        Text(
            text = "Wuthering Waves · Live Mod Injector",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFCBD5E1)
        )
    }
}

@Composable
fun CyberParticlesMotion(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val animY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "particleY"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val p1Y = (h - ((animY * h) % h))
        val p2Y = (h - (((animY + 0.35f) * h) % h))
        val p3Y = (h - (((animY + 0.7f) * h) % h))

        drawCircle(
            color = Color(0x9900F5D4),
            radius = 3.dp.toPx(),
            center = Offset(w * 0.25f, p1Y)
        )
        drawCircle(
            color = Color(0x99FFC107),
            radius = 2.5.dp.toPx(),
            center = Offset(w * 0.75f, p2Y)
        )
        drawCircle(
            color = Color(0x6600F5D4),
            radius = 2.dp.toPx(),
            center = Offset(w * 0.5f, p3Y)
        )
    }
}

@Composable
fun InstallCtaButton(
    isOperating: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(12.dp, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryMint,
            contentColor = Color(0xFF071018),
            disabledContainerColor = Color(0x3300F5D4),
            disabledContentColor = Color(0x66FFFFFF)
        )
    ) {
        if (isOperating) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color(0xFF071018),
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("ĐANG NẠP BẢN DỊCH...", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        } else {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("CÀI ĐẶT / CẬP NHẬT VIỆT HÓA", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun LaunchGameButton(context: Context) {
    Button(
        onClick = {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(GameDetector.activePackage)
                ?: pm.getLaunchIntentForPackage("com.kurogame.wutheringwaves.global")
                ?: pm.getLaunchIntentForPackage("com.kurogame.wutheringwaves.bilibili")
                ?: pm.getLaunchIntentForPackage("com.kurogame.wutheringwaves")
            if (intent != null) {
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {}
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0x991E2333),
            contentColor = PrimaryMint
        ),
        border = BorderStroke(1.dp, PrimaryMint.copy(alpha = 0.5f))
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("KHỞI ĐỘNG WUTHERING WAVES", fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun ConfigSummaryCard(
    selectedNameStyle: NameStyle,
    selectedFont: FontOption,
    fontScalePercent: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x33FFFFFF))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(14.dp))
            .clickable { onToggleExpand() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrimaryMint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = PrimaryMint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text("Cấu hình Việt Hóa:", fontSize = 11.sp, color = TextSecondary)
                Text(
                    text = "${selectedNameStyle.displayName.substringBefore(" (")} · ${selectedFont.displayName.substringBefore(" (")} · Cỡ chữ $fontScalePercent%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (expanded) "Thu gọn" else "Tùy chỉnh", fontSize = 12.sp, color = PrimaryMint, fontWeight = FontWeight.Bold)
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                contentDescription = null,
                tint = PrimaryMint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DetailedConfigCard(
    selectedNameStyle: NameStyle,
    onNameStyleChange: (NameStyle) -> Unit,
    selectedFont: FontOption,
    onFontChange: (FontOption) -> Unit,
    fontScalePercent: Int,
    onFontScaleChange: (Int) -> Unit,
    enabled: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x660E121B))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Phong cách tên nhân vật
        Text("1. Phong cách tên nhân vật:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryMint)
        NameStyle.entries.forEach { style ->
            val isSelected = selectedNameStyle == style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) PrimaryMint.copy(alpha = 0.12f) else Color.Transparent)
                    .border(
                        BorderStroke(1.dp, if (isSelected) PrimaryMint else Color(0x22FFFFFF)),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(enabled = enabled) { onNameStyleChange(style) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(style.displayName, fontSize = 12.5.sp, color = if (isSelected) Color.White else TextSecondary)
                RadioButton(
                    selected = isSelected,
                    onClick = { if (enabled) onNameStyleChange(style) },
                    enabled = enabled,
                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryMint)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x33000000))
                .padding(8.dp)
        ) {
            Text(
                text = if (selectedNameStyle == NameStyle.ENGLISH)
                    "Changli: \"Thế giới này tựa như một bàn cờ, mỗi bước đi đều định đoạt tương lai.\""
                else
                    "Trường Ly: \"Thiên địa tựa như bàn cờ, mỗi một nước cờ đều định đoạt tương lai.\"",
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic,
                color = Color(0xFFCBD5E1)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 2. Phông chữ tiếng Việt
        Text("2. Phông chữ tiếng Việt:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryGold)
        FontOption.entries.forEach { font ->
            val isSelected = selectedFont == font
            val fontFam = when (font) {
                FontOption.BE_VIETNAM_PRO -> FontFamily(Font(R.font.be_vietnam_pro_medium))
                FontOption.SVN_GLORIA -> FontFamily(Font(R.font.svn_gloria_hallelujah))
                FontOption.MONTSERRAT -> FontFamily(Font(R.font.montserrat_medium))
                FontOption.NONE -> FontFamily.Default
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) PrimaryGold.copy(alpha = 0.12f) else Color.Transparent)
                    .border(
                        BorderStroke(1.dp, if (isSelected) PrimaryGold else Color(0x22FFFFFF)),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(enabled = enabled) { onFontChange(font) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = font.displayName,
                        fontSize = 13.sp,
                        fontFamily = fontFam,
                        color = if (isSelected) Color.White else TextSecondary
                    )
                    Text(
                        text = "Vũ điệu thanh âm • Solaris-3",
                        fontSize = 11.5.sp,
                        fontFamily = fontFam,
                        color = if (isSelected) PrimaryGold else Color(0xFF94A3B8)
                    )
                }
                RadioButton(
                    selected = isSelected,
                    onClick = { if (enabled) onFontChange(font) },
                    enabled = enabled,
                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryGold)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 3. Thanh trượt điều chỉnh kích cỡ phông chữ (cá nhân hóa)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "3. Cỡ chữ trong game (Thanh trượt):",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AccentCyan.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                val tag = when (fontScalePercent) {
                    110 -> " (Khuyên dùng)"
                    100 -> " (Chuẩn game)"
                    140 -> " (Cực đại)"
                    80 -> " (Nhỏ nhất)"
                    else -> ""
                }
                Text(
                    text = "$fontScalePercent%$tag",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentCyan
                )
            }
        }

        Slider(
            value = fontScalePercent.toFloat(),
            onValueChange = { onFontScaleChange(it.roundToInt()) },
            valueRange = 80f..140f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = AccentCyan,
                activeTrackColor = AccentCyan,
                inactiveTrackColor = Color(0x33FFFFFF)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Phím mốc chọn nhanh
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(80 to "80%", 90 to "90%", 100 to "100%", 110 to "110% (Gợi ý)", 125 to "125%", 140 to "140%").forEach { (scale, label) ->
                val isSelected = fontScalePercent == scale
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = if (isSelected) AccentCyan else TextSecondary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = enabled) { onFontScaleChange(scale) }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }
        }

        // Khung xem trước mẫu phông chữ & cỡ chữ đang chọn
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x33000000))
                .border(BorderStroke(1.dp, Color(0x18FFFFFF)), RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            val selectedFam = when (selectedFont) {
                FontOption.BE_VIETNAM_PRO -> FontFamily(Font(R.font.be_vietnam_pro_medium))
                FontOption.SVN_GLORIA -> FontFamily(Font(R.font.svn_gloria_hallelujah))
                FontOption.MONTSERRAT -> FontFamily(Font(R.font.montserrat_medium))
                FontOption.NONE -> FontFamily.Default
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Xem trước phông chữ & cỡ chữ:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGold
                    )
                    Text(
                        text = "Tỷ lệ: $fontScalePercent%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan
                    )
                }
                Text(
                    text = "“Thanh âm ngân vang nơi hội tụ của vạn vật. Người lữ hành bước qua ngàn trùng dâu bể.”",
                    fontSize = (13.5f * (fontScalePercent / 100f)).sp,
                    fontFamily = selectedFam,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun SystemStatusCards(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    onRequestShizuku: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x33FFFFFF))
                .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text("Shizuku Binder", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isShizukuGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (isShizukuGranted) SuccessGreen else DangerRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isShizukuGranted) "Đã kết nối" else "Chưa cấp quyền",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isShizukuGranted) SuccessGreen else DangerRed
                )
            }
            if (!isShizukuGranted) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRequestShizuku,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text("Cấp quyền", fontSize = 10.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x33FFFFFF))
                .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text("Thư mục Game", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (gameStatus.isInstalled) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (gameStatus.isInstalled) SuccessGreen else DangerRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (gameStatus.isInstalled) (if (gameStatus.detectedVersion.isNotBlank()) "Bản ${gameStatus.detectedVersion}" else "~mods OK") else "Chưa thấy",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (gameStatus.isInstalled) SuccessGreen else DangerRed
                )
            }
        }
    }
}

@Composable
fun ConsoleTerminalCard(
    log: String,
    progress: Float,
    isOperating: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x9906080D))
            .border(BorderStroke(1.dp, Color(0x33FFFFFF)), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SHIZUKU CONSOLE", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PrimaryMint)
            Text("Priority _99_P", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
        }

        if (isOperating && progress >= 0f) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PrimaryMint,
                trackColor = Color(0x33FFFFFF)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = log,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = Color(0xFFCBD5E1),
            lineHeight = 15.sp
        )
    }
}

@Composable
fun LoopingVideoBackground(modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) return
    val lifecycleOwner = LocalLifecycleOwner.current

    val mediaPlayer = remember {
        MediaPlayer().apply {
            isLooping = true
            setVolume(0f, 0f)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (mediaPlayer.isPlaying) mediaPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    try {
                        mediaPlayer.start()
                    } catch (_: Exception) {}
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            } catch (_: Exception) {}
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                var surfaceObj: Surface? = null
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        try {
                            mediaPlayer.reset()
                            surfaceObj?.release()
                            val s = Surface(surface)
                            surfaceObj = s
                            mediaPlayer.setSurface(s)
                            val afd = ctx.resources.openRawResourceFd(R.raw.bg_video)
                            if (afd != null) {
                                mediaPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                                mediaPlayer.isLooping = true
                                mediaPlayer.setVolume(0f, 0f)
                                mediaPlayer.prepareAsync()
                                mediaPlayer.setOnPreparedListener { mp ->
                                    adjustVideoAspectRatio(this@apply, mp.videoWidth, mp.videoHeight, width, height)
                                    mp.start()
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        if (mediaPlayer.videoWidth > 0 && mediaPlayer.videoHeight > 0) {
                            adjustVideoAspectRatio(this@apply, mediaPlayer.videoWidth, mediaPlayer.videoHeight, width, height)
                        }
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try {
                            if (mediaPlayer.isPlaying) mediaPlayer.pause()
                            mediaPlayer.setSurface(null)
                            surfaceObj?.release()
                            surfaceObj = null
                        } catch (_: Exception) {}
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}

private fun adjustVideoAspectRatio(textureView: TextureView, videoWidth: Int, videoHeight: Int, viewWidth: Int, viewHeight: Int) {
    if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) return

    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val matrix = Matrix()

    if (viewRatio < videoRatio) {
        // Màn hình dọc điện thoại: video khớp theo chiều cao (fill height), crop ngang
        val scaleX = (viewHeight * videoRatio) / viewWidth
        val scaleY = 1.0f
        // Nhân vật Chisa ở khoảng vị trí ~46.5% chiều ngang video -> căn chính giữa màn hình
        val characterCenterX = 0.465f
        val dx = (viewWidth / 2f) - (characterCenterX * viewWidth * scaleX)
        matrix.postScale(scaleX, scaleY)
        matrix.postTranslate(dx, 0f)
    } else {
        // Màn hình ngang hoặc rộng
        val scaleX = 1.0f
        val scaleY = (viewWidth / videoRatio) / viewHeight
        val dy = (viewHeight / 2f) - (viewHeight * scaleY / 2f)
        matrix.postScale(scaleX, scaleY)
        matrix.postTranslate(0f, dy)
    }

    textureView.setTransform(matrix)
}

@Preview(name = "Trang 1: Liquid Glass Việt Hóa", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenPreview() {
    WuWaVietHoaTheme {
        HomeScreen(
            isShizukuGranted = true,
            gameStatus = GameStatus(
                isInstalled = true,
                hasDownloadedData = true,
                basePath = "/storage/emulated/0/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client",
                isPatched = false
            ),
            onRequestShizuku = {},
            onRefreshStatus = {}
        )
    }
}

@Preview(name = "Trang 2: Hướng Dẫn & Thông Báo", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun InfoAndGuideScreenPreview() {
    WuWaVietHoaTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
        ) {
            Image(
                painter = painterResource(id = R.drawable.bg_character),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                AppHeaderBar(
                    isShizukuGranted = true,
                    isCleanView = false,
                    onToggleView = {}
                )
                InfoAndGuideScreen()
            }
        }
    }
}
