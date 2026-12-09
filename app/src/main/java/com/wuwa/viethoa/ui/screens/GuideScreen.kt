package com.wuwa.viethoa.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wuwa.viethoa.R
import com.wuwa.viethoa.ui.theme.CardSurface
import com.wuwa.viethoa.ui.theme.DangerBorder
import com.wuwa.viethoa.ui.theme.DangerSurface
import com.wuwa.viethoa.ui.theme.DangerText
import com.wuwa.viethoa.ui.theme.OnPrimaryMint
import com.wuwa.viethoa.ui.theme.OutlineMint
import com.wuwa.viethoa.ui.theme.OutlineSubtle
import com.wuwa.viethoa.ui.theme.PrimaryGold
import com.wuwa.viethoa.ui.theme.PrimaryMint
import com.wuwa.viethoa.ui.theme.TextMuted
import com.wuwa.viethoa.ui.theme.TextPrimary
import com.wuwa.viethoa.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideScreen(
    appVersion: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Setup Guide
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = PrimaryMint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Hướng dẫn cài đặt",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryMint
                    )
                }

                GuideStepItem(
                    step = "1",
                    title = "Khởi động Shizuku trên điện thoại",
                    desc = "Mở ứng dụng Shizuku, bật Gỡ lỗi không dây (Wireless Debugging) trong Tùy chọn nhà phát triển và ghép nối (không cần Root)."
                )
                GuideStepItem(
                    step = "2",
                    title = "Cấp quyền truy cập cho app",
                    desc = "Nếu thanh trạng thái báo Chưa cấp Shizuku, nhấn Cấp quyền Shizuku và chọn Cho phép luôn luôn."
                )
                GuideStepItem(
                    step = "3",
                    title = "Tùy chỉnh và nạp bản dịch",
                    desc = "Chọn kiểu tên nhân vật (Quốc tế hoặc Hán Việt), phông chữ và cỡ chữ, rồi nhấn Cài đặt / Cập nhật Việt Hóa."
                )
                GuideStepItem(
                    step = "4",
                    title = "Chọn ngôn ngữ English trong game",
                    desc = "Mở Wuthering Waves → Cài đặt (Settings) → Ngôn ngữ (Language) → Chọn English để hiển thị Tiếng Việt."
                )
            }
        }

        // 2. Patch Information & Update Notice
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Thông tin bản dịch",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryGold
                    )
                }

                Text(
                    text = "Ứng dụng phiên bản $appVersion · Nạp trực tiếp gói Việt Hóa mới nhất từ GitHub Releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                Text(
                    text = "• Hỗ trợ cốt truyện chính tuyến, nhiệm vụ và thuật ngữ Wuthering Waves.\n" +
                        "• Tùy chọn 2 phong cách tên (Quốc tế / Hán Việt) và 4 tùy chọn phông chữ.\n" +
                        "• Tự động nhận diện Wuthering Waves bản Global và sửa lỗi OBB GetApps khi cần.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DangerSurface)
                        .border(BorderStroke(1.dp, DangerBorder.copy(alpha = 0.45f)), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = DangerText,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 1.dp)
                    )
                    Text(
                        text = "Lưu ý: Khi game có bản cập nhật trên Play Store hoặc TapTap, hãy bấm \"Gỡ bỏ Việt Hóa\" trước khi cập nhật game để tránh xung đột tệp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerText
                    )
                }
            }
        }

        // 3. Project & Community Support
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Dự án & Hỗ trợ",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoPairRow(label = "Phát triển", value = "ngduong137 (ZDUONGZ)", valueColor = PrimaryMint)
                    InfoPairRow(label = "Biên dịch", value = "WuWa VietHoa Team", valueColor = TextPrimary)
                    InfoPairRow(label = "Cơ chế nạp", value = "Kuro Hotpatch + UE4 ~mods", valueColor = PrimaryGold)
                    InfoPairRow(label = "Mã nguồn", value = "github.com/ZDUONGZ/WuWa_VietHoa_Mobile", valueColor = PrimaryMint)
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommunityLinkButton(
                        label = "GitHub",
                        icon = Icons.Default.Code,
                        accent = PrimaryMint,
                        onClick = { openExternalUrl("https://github.com/ZDUONGZ/WuWa_VietHoa_Mobile") }
                    )
                    CommunityLinkButton(
                        label = "Facebook",
                        icon = Icons.Default.Share,
                        accent = Color(0xFF60A5FA),
                        onClick = { openExternalUrl("https://www.facebook.com/nguyen.ai.duon/") }
                    )
                    CommunityLinkButton(
                        label = "TikTok",
                        icon = Icons.Default.Videocam,
                        accent = Color(0xFFF43F5E),
                        onClick = { openExternalUrl("https://www.tiktok.com/@ngduong.137") }
                    )
                }

                HorizontalDivider(color = OutlineSubtle)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ủng hộ & Hỗ trợ trực tiếp",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryMint
                        )
                    }

                    Text(
                        text = "Quét mã QR để ủng hộ nhóm hoặc liên hệ qua Facebook khi cần hỗ trợ cài đặt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.qr_support),
                            contentDescription = "Mã QR hỗ trợ và ủng hộ NGUYEN DAI DUONG",
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Text(
                        text = "NGUYEN DAI DUONG · Mọi ngân hàng / ví điện tử",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryMint,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideStepItem(
    step: String,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(PrimaryMint),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelMedium,
                color = OnPrimaryMint
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun InfoPairRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CommunityLinkButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = accent.copy(alpha = 0.12f),
            contentColor = accent
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
