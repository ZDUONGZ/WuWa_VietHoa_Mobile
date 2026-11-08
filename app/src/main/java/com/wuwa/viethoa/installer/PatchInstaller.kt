package com.wuwa.viethoa.installer

import android.content.Context
import com.wuwa.viethoa.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class NameStyle(val displayName: String, val assetKeyword: String, val targetFilename: String) {
    ENGLISH("Tên quốc tế (Jinhsi, Changli)", "EN", "WuWaVHEN_99_P.pak"),
    HAN_VIET("Tên Hán Việt (Kim Tịch, Trường Ly)", "HanViet", "WuWaVHHanViet_99_P.pak")
}

enum class FontOption(val displayName: String, val assetKeyword: String?, val targetFilename: String) {
    BE_VIETNAM_PRO("Phông chữ Be Vietnam Pro (Khuyên dùng)", "BeVietnam", "Font_BeVietnamPro_100_P.pak"),
    SVN_GLORIA("Phông chữ SVN-Gloria Hallelujah", "Gloria", "Font_Gloria_100_P.pak"),
    MONTSERRAT("Phông chữ Montserrat", "Montserrat", "Font_Montserrat_100_P.pak"),
    NONE("Phông mặc định của game (Lagu Sans)", null, "Font_100_P.pak")
}

enum class FontSizeScale(val displayName: String, val scaleValue: Float, val description: String) {
    COMPACT("Nhỏ (90%)", 0.90f, "Gọn gàng, tối ưu không gian hiển thị"),
    STANDARD("Chuẩn (100%)", 1.00f, "Kích thước mặc định của game"),
    MEDIUM_LARGE("Lớn vừa (110%)", 1.10f, "Khuyên dùng cho mobile (dễ đọc phụ đề)"),
    LARGE("Lớn (120%)", 1.20f, "Chữ to rõ, dễ đọc nhiệm vụ & kỹ năng"),
    EXTRA_LARGE("Rất lớn (130%)", 1.30f, "Phóng to tối đa cho máy nhỏ hoặc mắt kém")
}

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long
)

object PatchInstaller {

    // Kho lưu trữ phát hành bản dịch
    var githubRepo: String = "ZDUONGZ/WuWa_VietHoa"

    // Fallback CDN nếu không lấy được từ GitHub Releases API
    private const val FALLBACK_RELEASE_URL = "https://github.com/ZDUONGZ/WuWa_VietHoa/releases/latest/download"

    fun updateEngineIniScale(content: String, scale: Float): String {
        val sectionHeader = "[/Script/Engine.UserInterfaceSettings]"
        val scaleLine = String.format(java.util.Locale.US, "ApplicationScale=%.6f", scale)

        val lines = content.lines()
        val newLines = mutableListOf<String>()
        var inSection = false
        var sectionFound = false
        var scaleSet = false

        for (line in lines) {
            val stripped = line.trim()
            if (stripped.startsWith("[") && stripped.endsWith("]")) {
                if (inSection) {
                    if (!scaleSet) {
                        newLines.add(scaleLine)
                        scaleSet = true
                    }
                    inSection = false
                }
                if (stripped.equals(sectionHeader, ignoreCase = true)) {
                    inSection = true
                    sectionFound = true
                    newLines.add(sectionHeader)
                    continue
                }
            } else if (inSection) {
                if (stripped.startsWith("ApplicationScale=", ignoreCase = true)) {
                    newLines.add(scaleLine)
                    scaleSet = true
                    continue
                }
            }
            newLines.add(line)
        }

        if (inSection && !scaleSet) {
            newLines.add(scaleLine)
            scaleSet = true
        }

        if (!sectionFound) {
            if (newLines.isNotEmpty() && newLines.last().isNotBlank()) {
                newLines.add("")
            }
            newLines.add(sectionHeader)
            newLines.add(scaleLine)
        }

        return newLines.joinToString("\n").trimEnd() + "\n"
    }

    fun resetEngineIniScale(content: String): String {
        return updateEngineIniScale(content, 1.0f)
    }

    fun findMatchingPakAsset(assets: List<ReleaseAsset>, nameStyle: NameStyle): ReleaseAsset? {
        return assets.find { asset ->
            if (!asset.name.endsWith(".pak", ignoreCase = true)) return@find false
            when (nameStyle) {
                NameStyle.ENGLISH -> {
                    asset.name.contains("VHEN", ignoreCase = true) ||
                    asset.name.contains("WuWaVH_EN", ignoreCase = true) ||
                    asset.name.contains("WUWAMOD", ignoreCase = true) ||
                    asset.name.contains("_EN_", ignoreCase = true) ||
                    (asset.name.contains("EN", ignoreCase = false) && !asset.name.contains("HanViet", ignoreCase = true) && !asset.name.contains("HV", ignoreCase = true))
                }
                NameStyle.HAN_VIET -> {
                    asset.name.contains("HanViet", ignoreCase = true) ||
                    asset.name.contains("HV", ignoreCase = false)
                }
            }
        }
    }

    fun findMatchingFontAsset(assets: List<ReleaseAsset>, fontOption: FontOption): ReleaseAsset? {
        val keyword = fontOption.assetKeyword ?: return null
        return assets.find { asset ->
            if (!asset.name.endsWith(".pak", ignoreCase = true)) return@find false
            asset.name.contains(keyword, ignoreCase = true)
        }
    }

    suspend fun autoRepairGetAppsObbIfNeeded() {
        val checkScript = "if [ ! -f \"${GameDetector.PAKS_PATH}/pakchunk0-Android_ASTC.pak\" ]; then " +
            "apkPath=\$(pm path ${GameDetector.activePackage} 2>/dev/null | grep 'split_obbassets' | cut -d: -f2 | tr -d '\\r\\n'); " +
            "if [ -n \"\$apkPath\" ] && [ -f \"\$apkPath\" ]; then " +
            "tmpObb=\"/data/local/tmp/main_obb.tmp\"; " +
            "unzip -p \"\$apkPath\" assets/main.obb.png > \"\$tmpObb\" 2>/dev/null; " +
            "if [ -s \"\$tmpObb\" ]; then " +
            "unzip -o \"\$tmpObb\" -d \"${GameDetector.BASE_PATH}/\" 2>/dev/null; " +
            "mkdir -p \"/storage/emulated/0/Android/obb/${GameDetector.activePackage}\"; " +
            "cp \"\$tmpObb\" \"/storage/emulated/0/Android/obb/${GameDetector.activePackage}/main.182544764.${GameDetector.activePackage}.obb\" 2>/dev/null; " +
            "chmod -R 775 \"${GameDetector.BASE_PATH}/Client/Content\" 2>/dev/null; " +
            "rm -f \"\$tmpObb\"; " +
            "fi; fi; fi"
        ShizukuManager.executeCommand(checkScript)
    }

    suspend fun installPatch(
        context: Context,
        nameStyle: NameStyle,
        fontOption: FontOption = FontOption.BE_VIETNAM_PRO,
        fontScale: Float = 1.10f,
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir
        val localPakFile = File(cacheDir, "patch_temp.pak")
        val localFontFile = File(cacheDir, "font_temp.pak")

        try {
            // 1. Chuẩn bị thư mục mods theo chuẩn Unreal Engine (~mods)
            onProgress("1/5: Đang chuẩn bị thư mục mods (~mods)...", -1f)
            autoRepairGetAppsObbIfNeeded()
            val prepCmd = "mkdir -p \"${GameDetector.MODS_PATH}\" && rm -rf \"${GameDetector.LEGACY_MODS_PATH}\""
            val mkdirResult = ShizukuManager.executeCommand(prepCmd)
            if (!mkdirResult.isSuccess) {
                onProgress("Lỗi tạo thư mục mods: ${mkdirResult.stderr}", 0f)
                return@withContext false
            }

            // 2. Lấy thông tin Asset mới nhất từ GitHub Releases
            onProgress("2/5: Đang kiểm tra bản dịch mới nhất trên GitHub...", -1f)
            val releaseAssets = fetchLatestReleaseAssets(githubRepo)

            // Tìm asset phù hợp theo kiểu tên
            val pakAsset = findMatchingPakAsset(releaseAssets, nameStyle)

            val downloadUrl = pakAsset?.downloadUrl 
                ?: "$FALLBACK_RELEASE_URL/${nameStyle.targetFilename}"

            onProgress("Đang tải gói dịch (${nameStyle.displayName})...", 0f)
            val downloaded = downloadFileWithProgress(downloadUrl, localPakFile) { percent ->
                onProgress("Đang tải dữ liệu: $percent%", percent / 100f)
            }

            if (!downloaded || !localPakFile.exists() || localPakFile.length() < 1024 * 1024) {
                onProgress("Lỗi: File tải về không hợp lệ hoặc mạng bị gián đoạn.", 0f)
                return@withContext false
            }

            // 3. Nạp file qua Shizuku vào thư mục ~mods
            onProgress("3/5: Đang nạp bản dịch vào game qua Shizuku...", -1f)
            val cleanOldPakCmd = "rm -f \"${GameDetector.MODS_PATH}/WuWaVH_\"*.pak \"${GameDetector.MODS_PATH}/WuWaVHEN_\"*.pak \"${GameDetector.MODS_PATH}/WuWaVHHanViet_\"*.pak \"${GameDetector.MODS_PATH}/WUWAMOD_\"*.pak"
            ShizukuManager.executeCommand(cleanOldPakCmd)

            val copyCmd = "cp -f \"${localPakFile.absolutePath}\" \"${GameDetector.MODS_PATH}/${nameStyle.targetFilename}\""
            val copyResult = ShizukuManager.executeCommand(copyCmd)

            if (!copyResult.isSuccess) {
                onProgress("Lỗi sao chép file: ${copyResult.stderr}", 0f)
                return@withContext false
            }

            // 4. Xử lý Font
            if (fontOption.assetKeyword != null) {
                onProgress("4/5: Đang cấu hình phông chữ (${fontOption.displayName})...", -1f)
                var fontReady = false

                // 4a. Kiểm tra nếu file font pak đã được đóng gói sẵn trong App assets
                try {
                    val assetList = context.assets.list("fonts") ?: emptyArray()
                    val bundledPak = assetList.find { it.contains(fontOption.assetKeyword, ignoreCase = true) }
                    if (bundledPak != null) {
                        context.assets.open("fonts/$bundledPak").use { input ->
                            FileOutputStream(localFontFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        fontReady = localFontFile.exists() && localFontFile.length() > 0
                    }
                } catch (_: Exception) {
                    fontReady = false
                }

                // 4b. Nếu không có file nạp sẵn, tải qua mạng
                if (!fontReady) {
                    val fontAsset = findMatchingFontAsset(releaseAssets, fontOption)
                    val fontUrl = fontAsset?.downloadUrl ?: "$FALLBACK_RELEASE_URL/${fontOption.targetFilename}"
                    fontReady = downloadFileWithProgress(fontUrl, localFontFile) { percent ->
                        onProgress("Đang tải phông chữ: $percent%", percent / 100f)
                    }
                }

                if (fontReady) {
                    val cleanOldFontCmd = "rm -f \"${GameDetector.MODS_PATH}/WahuFont_\"*.pak \"${GameDetector.MODS_PATH}/Font_\"*.pak"
                    ShizukuManager.executeCommand(cleanOldFontCmd)

                    val copyFontCmd = "cp -f \"${localFontFile.absolutePath}\" \"${GameDetector.MODS_PATH}/${fontOption.targetFilename}\""
                    val fontResult = ShizukuManager.executeCommand(copyFontCmd)
                    if (!fontResult.isSuccess) {
                        onProgress("Cảnh báo lỗi sao chép font: ${fontResult.stderr}", 0f)
                    }
                }
            } else {
                // Xóa font mod nếu chọn mặc định của game
                ShizukuManager.executeCommand("rm -f \"${GameDetector.MODS_PATH}/WahuFont_\"*.pak \"${GameDetector.MODS_PATH}/Font_\"*.pak")
            }

            // 5. Cấu hình cỡ chữ (Font Size Scale via Engine.ini)
            val percent = (fontScale * 100).toInt()
            onProgress("5/5: Đang áp dụng cỡ chữ ($percent%)...", -1f)
            try {
                ShizukuManager.executeCommand("mkdir -p \"${GameDetector.CONFIG_ANDROID_PATH}\"")
                val readIniResult = ShizukuManager.executeCommand("cat \"${GameDetector.ENGINE_INI_PATH}\"")
                val currentIniContent = if (readIniResult.isSuccess) readIniResult.stdout else ""
                val newIniContent = updateEngineIniScale(currentIniContent, fontScale)

                val localIniFile = File(cacheDir, "Engine.ini")
                localIniFile.writeText(newIniContent, Charsets.UTF_8)

                ShizukuManager.executeCommand("cp -f \"${localIniFile.absolutePath}\" \"${GameDetector.ENGINE_INI_PATH}\"")
                ShizukuManager.executeCommand("chmod 664 \"${GameDetector.ENGINE_INI_PATH}\"")
                localIniFile.delete()
            } catch (e: Exception) {
                // Tiếp tục tiến trình nếu cập nhật ini gặp lỗi nhẹ
            }

            // 6. Cấp quyền đọc toàn bộ cho user game (u0_aXXX)
            ShizukuManager.executeCommand("chmod -R 777 \"${GameDetector.MODS_PATH}\"")

            onProgress("Hoàn tất! Mở Wuthering Waves -> Cài đặt (Settings) -> Ngôn ngữ (Language) -> Chọn English.", 1f)
            true
        } catch (e: Exception) {
            onProgress("Lỗi: ${e.localizedMessage}", 0f)
            false
        } finally {
            localPakFile.delete()
            localFontFile.delete()
        }
    }

    suspend fun installPatch(
        context: Context,
        nameStyle: NameStyle,
        fontOption: FontOption,
        fontSizeScale: FontSizeScale,
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = installPatch(context, nameStyle, fontOption, fontSizeScale.scaleValue, onProgress)

    suspend fun uninstallPatch(
        context: Context? = null,
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            onProgress("Đang khôi phục cài đặt gốc và xóa bản dịch...", -1f)

            // Khôi phục cỡ chữ về chuẩn 100% (1.0f) trong Engine.ini
            try {
                val readIniResult = ShizukuManager.executeCommand("cat \"${GameDetector.ENGINE_INI_PATH}\"")
                if (readIniResult.isSuccess && readIniResult.stdout.isNotBlank()) {
                    val resetIni = resetEngineIniScale(readIniResult.stdout)
                    val localIniFile = if (context != null) File(context.cacheDir, "Engine.ini") else File.createTempFile("Engine", ".ini")
                    localIniFile.writeText(resetIni, Charsets.UTF_8)
                    ShizukuManager.executeCommand("cp -f \"${localIniFile.absolutePath}\" \"${GameDetector.ENGINE_INI_PATH}\"")
                    ShizukuManager.executeCommand("chmod 664 \"${GameDetector.ENGINE_INI_PATH}\"")
                    localIniFile.delete()
                }
            } catch (_: Exception) {}

            // Xóa triệt để cả thư mục ~mods và ~WuWaMods cũ
            val rmCmd = "rm -rf \"${GameDetector.MODS_PATH}\" \"${GameDetector.LEGACY_MODS_PATH}\""
            val rmResult = ShizukuManager.executeCommand(rmCmd)
            if (rmResult.isSuccess) {
                onProgress("Đã gỡ bỏ bản dịch hoàn toàn. Game đã quay lại ngôn ngữ và cỡ chữ gốc!", 1f)
                true
            } else {
                onProgress("Lỗi khi gỡ: ${rmResult.stderr}", 0f)
                false
            }
        } catch (e: Exception) {
            onProgress("Lỗi: ${e.localizedMessage}", 0f)
            false
        }
    }

    // Lấy danh sách link tải assets từ GitHub Releases API
    private fun fetchLatestReleaseAssets(repo: String): List<ReleaseAsset> {
        val list = mutableListOf<ReleaseAsset>()
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            conn = URL(apiUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "WuWa-VietHoa-Mobile")
            conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val root = JSONObject(jsonStr)
                val assets = root.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val obj = assets.getJSONObject(i)
                        list.add(
                            ReleaseAsset(
                                name = obj.getString("name"),
                                downloadUrl = obj.getString("browser_download_url"),
                                size = obj.optLong("size", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Dùng URL fallback trực tiếp nếu GitHub API bị chặn/rate-limit
        } finally {
            conn?.disconnect()
        }
        return list
    }

    // Tải file có hỗ trợ tự động chuyển hướng HTTP 302/301 của GitHub và cập nhật % tiến trình
    private fun downloadFileWithProgress(
        urlString: String,
        outputFile: File,
        onProgress: (Int) -> Unit
    ): Boolean {
        var currentUrl = urlString
        var redirectCount = 0
        val maxRedirects = 5

        try {
            while (redirectCount < maxRedirects) {
                val url = URL(currentUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = false // Tự xử lý redirect để tránh lỗi cross-protocol

                try {
                    conn.connect()
                    val code = conn.responseCode
                    if (code in 301..308) {
                        val location = conn.getHeaderField("Location") ?: return false
                        currentUrl = location
                        redirectCount++
                        continue
                    }

                    if (code !in 200..299) return false

                    val totalLength = conn.contentLengthLong
                    outputFile.parentFile?.mkdirs()

                    conn.inputStream.use { input ->
                        FileOutputStream(outputFile).use { output ->
                            val buffer = ByteArray(65536)
                            var bytesRead: Int
                            var downloadedBytes: Long = 0
                            var lastReportedPercent = -1

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloadedBytes += bytesRead

                                if (totalLength > 0) {
                                    val percent = ((downloadedBytes * 100) / totalLength).toInt()
                                    if (percent != lastReportedPercent) {
                                        lastReportedPercent = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                        }
                    }
                    return true
                } finally {
                    conn.disconnect()
                }
            }
        } catch (_: Exception) {
            return false
        }
        return false
    }
}
