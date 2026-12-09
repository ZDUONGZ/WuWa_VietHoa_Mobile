package com.wuwa.viethoa.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwa.viethoa.R
import com.wuwa.viethoa.installer.FontOption
import com.wuwa.viethoa.installer.GameDetector
import com.wuwa.viethoa.installer.GameStatus
import com.wuwa.viethoa.installer.NameStyle
import com.wuwa.viethoa.ui.theme.AccentCyan
import com.wuwa.viethoa.ui.theme.DangerBorder
import com.wuwa.viethoa.ui.theme.DangerText
import com.wuwa.viethoa.ui.theme.DarkBackground
import com.wuwa.viethoa.ui.theme.OnPrimaryMint
import com.wuwa.viethoa.ui.theme.OutlineMint
import com.wuwa.viethoa.ui.theme.OutlineSubtle
import com.wuwa.viethoa.ui.theme.PrimaryGold
import com.wuwa.viethoa.ui.theme.PrimaryMint
import com.wuwa.viethoa.ui.theme.SheetSurface
import com.wuwa.viethoa.ui.theme.SuccessGreen
import com.wuwa.viethoa.ui.theme.SurfaceElevated
import com.wuwa.viethoa.ui.theme.TextMuted
import com.wuwa.viethoa.ui.theme.TextPrimary
import com.wuwa.viethoa.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val FONT_SCALE_PRESETS = listOf(80, 90, 100, 110, 125, 140)

@Composable
fun PatchScreen(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    selectedNameStyle: NameStyle,
    onNameStyleChange: (NameStyle) -> Unit,
    selectedFont: FontOption,
    onFontChange: (FontOption) -> Unit,
    fontScalePercent: Int,
    onFontScaleChange: (Int) -> Unit,
    selectedLocalPakName: String? = null,
    onPickLocalPak: () -> Unit = {},
    onClearLocalPak: () -> Unit = {},
    isOperating: Boolean,
    progressPercent: Float,
    statusLog: String,
    hasStatusUpdate: Boolean,
    isCleanView: Boolean,
    onRequestShizuku: () -> Unit,
    onRefreshStatus: () -> Unit,
    onInstallClick: () -> Unit,
    onUninstallRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showConfigSection by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(
            modifier = Modifier
                .weight(if (isCleanView) 1f else 0.16f)
                .animateContentSize()
        )

        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = sheetShape,
            color = SheetSurface,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        OutlineMint,
                        OutlineSubtle,
                        Color.Transparent
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isCleanView) Modifier.verticalScroll(rememberScrollState())
                        else Modifier
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(OutlineMint)
                )

                if (!isCleanView) {
                    SystemReadinessStrip(
                        isShizukuGranted = isShizukuGranted,
                        gameStatus = gameStatus,
                        isOperating = isOperating,
                        onRequestShizuku = onRequestShizuku,
                        onRefreshStatus = onRefreshStatus
                    )
                }

                InstallActionButton(
                    isOperating = isOperating,
                    enabled = isShizukuGranted && gameStatus.isInstalled && !isOperating,
                    onClick = onInstallClick
                )

                if (gameStatus.isPatched && !isOperating) {
                    LaunchGameButton(context = context)
                }

                ConfigSummaryRow(
                    selectedNameStyle = selectedNameStyle,
                    selectedFont = selectedFont,
                    fontScalePercent = fontScalePercent,
                    expanded = showConfigSection && !isCleanView,
                    enabled = !isCleanView,
                    onToggleExpand = { showConfigSection = !showConfigSection }
                )

                AnimatedVisibility(visible = showConfigSection && !isCleanView) {
                    DetailedConfigPanel(
                        selectedNameStyle = selectedNameStyle,
                        onNameStyleChange = onNameStyleChange,
                        selectedFont = selectedFont,
                        onFontChange = onFontChange,
                        fontScalePercent = fontScalePercent,
                        onFontScaleChange = onFontScaleChange,
                        selectedLocalPakName = selectedLocalPakName,
                        onPickLocalPak = onPickLocalPak,
                        onClearLocalPak = onClearLocalPak,
                        enabled = !isOperating
                    )
                }

                if (!isCleanView && (isOperating || hasStatusUpdate)) {
                    OperationStatusStrip(
                        statusLog = statusLog,
                        progressPercent = progressPercent,
                        isOperating = isOperating
                    )
                }

                if (!isCleanView) {
                    val canUninstall = isShizukuGranted && gameStatus.isPatched && !isOperating
                    OutlinedButton(
                        onClick = onUninstallRequest,
                        enabled = canUninstall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (canUninstall) DangerBorder.copy(alpha = 0.65f) else OutlineSubtle
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DangerText,
                            disabledContentColor = TextSecondary.copy(alpha = 0.65f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gỡ bỏ Việt Hóa (về bản gốc)",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemReadinessStrip(
    isShizukuGranted: Boolean,
    gameStatus: GameStatus,
    isOperating: Boolean,
    onRequestShizuku: () -> Unit,
    onRefreshStatus: () -> Unit
) {
    if (!isShizukuGranted || !gameStatus.isInstalled) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, DangerBorder.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = DangerText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (!isShizukuGranted) {
                            "Cần cấp quyền Shizuku để truy cập thư mục Android/data của game."
                        } else {
                            "Chưa tìm thấy dữ liệu Wuthering Waves trên thiết bị."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isShizukuGranted) {
                    Button(
                        onClick = onRequestShizuku,
                        enabled = !isOperating,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryMint,
                            contentColor = OnPrimaryMint
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Cấp quyền Shizuku",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onRefreshStatus,
                        enabled = !isOperating,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineMint),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryMint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Kiểm tra lại thư mục game",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (gameStatus.isPatched) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (gameStatus.isPatched) SuccessGreen else PrimaryGold,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (gameStatus.detectedVersion.isNotBlank()) {
                        "Wuthering Waves ${gameStatus.detectedVersion}"
                    } else {
                        "Wuthering Waves (đã tìm thấy)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (gameStatus.isPatched) "Đã cài bản Việt Hóa" else "Chưa cài bản Việt Hóa",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (gameStatus.isPatched) SuccessGreen else TextSecondary
                )
            }
            IconButton(
                onClick = onRefreshStatus,
                enabled = !isOperating,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Làm mới trạng thái game",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun InstallActionButton(
    isOperating: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryMint,
            contentColor = OnPrimaryMint,
            disabledContainerColor = SurfaceElevated,
            disabledContentColor = TextMuted
        )
    ) {
        if (isOperating) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = PrimaryMint,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Đang nạp bản dịch...",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        } else {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cài đặt / Cập nhật Việt Hóa",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LaunchGameButton(context: Context) {
    FilledTonalButton(
        onClick = {
            val pm = context.packageManager
            val intent = (
                pm.getLaunchIntentForPackage(GameDetector.activePackage)
                    ?: GameDetector.SUPPORTED_PACKAGES.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) }
                )?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (intent != null) {
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Không thể mở game: ${e.message ?: "lỗi không xác định"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                Toast.makeText(
                    context,
                    "Không tìm thấy Wuthering Waves trên thiết bị",
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = SurfaceElevated,
            contentColor = PrimaryMint
        ),
        border = BorderStroke(1.dp, OutlineMint)
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Mở Wuthering Waves",
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun ConfigSummaryRow(
    selectedNameStyle: NameStyle,
    selectedFont: FontOption,
    fontScalePercent: Int,
    expanded: Boolean,
    enabled: Boolean,
    onToggleExpand: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, if (expanded) OutlineMint else OutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { stateDescription = if (expanded) "Đã mở rộng" else "Đã thu gọn" }
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onToggleExpand)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = PrimaryMint,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Cấu hình bản dịch",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = "${selectedNameStyle.shortLabel()} · ${selectedFont.shortLabel()} · Cỡ chữ $fontScalePercent%",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            if (enabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (expanded) "Thu gọn" else "Tùy chỉnh",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryMint
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = PrimaryMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailedConfigPanel(
    selectedNameStyle: NameStyle,
    onNameStyleChange: (NameStyle) -> Unit,
    selectedFont: FontOption,
    onFontChange: (FontOption) -> Unit,
    fontScalePercent: Int,
    onFontScaleChange: (Int) -> Unit,
    selectedLocalPakName: String?,
    onPickLocalPak: () -> Unit,
    onClearLocalPak: () -> Unit,
    enabled: Boolean
) {
    val beVietnamFont = remember { FontFamily(Font(R.font.be_vietnam_pro_medium)) }
    val svnGloriaFont = remember { FontFamily(Font(R.font.svn_gloria_hallelujah)) }
    val montserratFont = remember { FontFamily(Font(R.font.montserrat_medium)) }

    fun fontFamilyFor(option: FontOption): FontFamily = when (option) {
        FontOption.BE_VIETNAM_PRO -> beVietnamFont
        FontOption.SVN_GLORIA -> svnGloriaFont
        FontOption.MONTSERRAT -> montserratFont
        FontOption.NONE -> FontFamily.Default
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Kiểu tên nhân vật",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )

            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NameStyle.entries.forEach { style ->
                    val isSelected = selectedNameStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) PrimaryMint.copy(alpha = 0.14f) else DarkBackground.copy(alpha = 0.35f))
                            .then(
                                if (isSelected) Modifier.border(BorderStroke(1.dp, PrimaryMint), RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onNameStyleChange(style) }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = style.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            enabled = enabled,
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryMint)
                        )
                    }
                }
            }

            HorizontalDivider(color = OutlineSubtle)

            Text(
                text = "Phông chữ tiếng Việt",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )

            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FontOption.entries.forEach { font ->
                    val isSelected = selectedFont == font
                    val fontFam = fontFamilyFor(font)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) PrimaryGold.copy(alpha = 0.14f) else DarkBackground.copy(alpha = 0.35f))
                            .then(
                                if (isSelected) Modifier.border(BorderStroke(1.dp, PrimaryGold), RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onFontChange(font) }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = font.cleanOptionTitle(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = fontFam,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                            Text(
                                text = "Vũ điệu thanh âm • Solaris-3",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFam),
                                color = if (isSelected) PrimaryGold else TextMuted
                            )
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            enabled = enabled,
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryGold)
                        )
                    }
                }
            }

            HorizontalDivider(color = OutlineSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cỡ chữ trong game",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                val tag = when (fontScalePercent) {
                    110 -> "Khuyên dùng"
                    100 -> "Chuẩn game"
                    140 -> "Tối đa"
                    80 -> "Nhỏ nhất"
                    else -> ""
                }
                val suffix = if (tag.isNotEmpty()) " ($tag)" else ""
                Text(
                    text = "$fontScalePercent%$suffix",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = PrimaryMint
                )
            }

            Slider(
                value = fontScalePercent.toFloat(),
                onValueChange = { onFontScaleChange(it.roundToInt()) },
                valueRange = 80f..140f,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = PrimaryMint,
                    activeTrackColor = PrimaryMint,
                    inactiveTrackColor = OutlineSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FONT_SCALE_PRESETS.forEach { scale ->
                    val isSelected = fontScalePercent == scale
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) PrimaryMint.copy(alpha = 0.16f) else DarkBackground.copy(alpha = 0.45f))
                            .then(
                                if (isSelected) Modifier.border(BorderStroke(1.dp, PrimaryMint), RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onFontScaleChange(scale) }
                            )
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$scale%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (isSelected) PrimaryMint else TextSecondary
                        )
                    }
                }
            }

            // Unified live preview showing both name style and font + scale
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkBackground.copy(alpha = 0.72f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Xem trước hiển thị",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryGold
                    )
                    Text(
                        text = "${selectedFont.shortLabel()} · $fontScalePercent%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = TextSecondary
                    )
                }
                Text(
                    text = if (selectedNameStyle == NameStyle.ENGLISH) {
                        "Changli: “Thế giới này tựa như một bàn cờ, mỗi bước đi đều định đoạt tương lai.”"
                    } else {
                        "Trường Ly: “Thiên địa tựa như bàn cờ, mỗi một nước cờ đều định đoạt tương lai.”"
                    },
                    fontSize = (13.5f * (fontScalePercent / 100f)).sp,
                    lineHeight = (19f * (fontScalePercent / 100f)).sp,
                    fontFamily = fontFamilyFor(selectedFont),
                    fontStyle = FontStyle.Normal,
                    color = TextPrimary
                )
            }

            HorizontalDivider(color = OutlineSubtle)

            Text(
                text = "Nguồn gói dịch (.pak)",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )

            Text(
                text = if (selectedLocalPakName != null) {
                    "Đã chọn từ máy: $selectedLocalPakName"
                } else {
                    "Mặc định: tự tải từ GitHub hoặc dùng tệp sẵn có trong thư mục Download."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (selectedLocalPakName != null) PrimaryMint else TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickLocalPak,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OutlineMint),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryMint),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedLocalPakName != null) "Đổi file .pak" else "Chọn file .pak từ máy",
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center
                    )
                }

                if (selectedLocalPakName != null) {
                    OutlinedButton(
                        onClick = onClearLocalPak,
                        enabled = enabled,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Tự động",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationStatusStrip(
    statusLog: String,
    progressPercent: Float,
    isOperating: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkBackground.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isOperating) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tiến trình cài đặt",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryMint
                    )
                    if (progressPercent >= 0f) {
                        Text(
                            text = "${(progressPercent * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = PrimaryMint
                        )
                    }
                }
                if (progressPercent >= 0f) {
                    LinearProgressIndicator(
                        progress = { progressPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryMint,
                        trackColor = OutlineSubtle
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryMint,
                        trackColor = OutlineSubtle
                    )
                }
            }

            Text(
                text = statusLog,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

private fun NameStyle.shortLabel(): String = when (this) {
    NameStyle.ENGLISH -> "Tên quốc tế"
    NameStyle.HAN_VIET -> "Tên Hán Việt"
}

private fun FontOption.shortLabel(): String = when (this) {
    FontOption.BE_VIETNAM_PRO -> "Be Vietnam Pro"
    FontOption.SVN_GLORIA -> "SVN-Gloria"
    FontOption.MONTSERRAT -> "Montserrat"
    FontOption.NONE -> "Mặc định game"
}

private fun FontOption.cleanOptionTitle(): String = when (this) {
    FontOption.BE_VIETNAM_PRO -> "Be Vietnam Pro (Khuyên dùng)"
    FontOption.SVN_GLORIA -> "SVN-Gloria Hallelujah"
    FontOption.MONTSERRAT -> "Montserrat"
    FontOption.NONE -> "Mặc định của game (Lagu Sans)"
}
