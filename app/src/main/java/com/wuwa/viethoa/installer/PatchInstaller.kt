package com.wuwa.viethoa.installer

import android.content.Context
import android.net.Uri
import com.wuwa.viethoa.shizuku.ShellResult
import com.wuwa.viethoa.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale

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

data class InstalledModItem(
    val fileName: String,
    val pakBaseName: String,
    val sizeBytes: Long,
    val sha1: String,
    val isSkin: Boolean
)

data class ModConflict(
    val targetName: String,
    val conflictingMods: List<String>,
    val description: String
)

object PatchInstaller {

    // Kho lưu trữ phát hành bản dịch chính thức của tác giả ngduong137
    var githubRepo: String = "ZDUONGZ/WuWa_VietHoa_Mobile"
    private const val FALLBACK_GITHUB_REPO = "ZDUONGZ/WuWa_VietHoa_Mobile"

    // Fallback CDN nếu không lấy được từ GitHub Releases API
    private const val FALLBACK_RELEASE_URL = "https://github.com/ZDUONGZ/WuWa_VietHoa_Mobile/releases/latest/download"

    // Định danh sao lưu độc quyền của dự án ngduong137
    const val BACKUP_SUFFIX = ".orig_ngduong137"
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private const val UE_PAK_MAGIC = 0x5A6F12E1

    internal fun getWorkDir(context: Context): File {
        val dir = context.externalCacheDir ?: context.cacheDir
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Kiểm tra tệp tin có đúng cấu trúc footer Unreal Engine .pak (magic 0x5A6F12E1) hay không.
     */
    fun isValidPakFile(file: File): Boolean {
        if (!file.exists() || file.length() < 204L) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val tailLen = minOf(file.length(), 221L).toInt()
                raf.seek(file.length() - tailLen)
                val tail = ByteArray(tailLen)
                raf.readFully(tail)
                for (i in tail.size - 4 downTo 0) {
                    val magic = (tail[i].toInt() and 0xFF) or
                        ((tail[i + 1].toInt() and 0xFF) shl 8) or
                        ((tail[i + 2].toInt() and 0xFF) shl 16) or
                        ((tail[i + 3].toInt() and 0xFF) shl 24)
                    if (magic == UE_PAK_MAGIC) return true
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun localPakCandidateNames(nameStyle: NameStyle): List<String> = when (nameStyle) {
        NameStyle.ENGLISH -> listOf("WuWaVHEN_99_P.pak", "WuWaVH_EN_99_P.pak", "WUWAMOD_99_P.pak")
        NameStyle.HAN_VIET -> listOf("WuWaVHHanViet_99_P.pak", "WuWaVH_HanViet_99_P.pak")
    }

    /**
     * Tính toán SHA-1 checksum dạng hex chữ thường của một tệp tin.
     * Tương thích hoàn toàn với định dạng hash trong file Mount của Kuro Games.
     */
    fun calculateSha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(256 * 1024)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        val hash = digest.digest()
        val hex = CharArray(hash.size * 2)
        for (i in hash.indices) {
            val b = hash[i].toInt() and 0xFF
            hex[i * 2] = HEX_CHARS[b ushr 4]
            hex[i * 2 + 1] = HEX_CHARS[b and 0x0F]
        }
        return String(hex)
    }

    /**
     * Tạo dòng khai báo mount theo chuẩn cấu trúc nạp Hotpatch của Kuro Games:
     * Resource/Base/<TênFileKhôngĐuôiPak>,<DungLượngBytes>,<SHA1>,,,
     */
    fun generateMountEntry(
        pakFile: File,
        relativePrefix: String = "Resource/Base",
        targetPakFileName: String = pakFile.name
    ): String {
        val safeName = sanitizePakFileName(targetPakFileName)
        val nameWithoutExt = safeName.removeSuffix(".pak")
        val size = pakFile.length()
        val sha1 = calculateSha1(pakFile)
        return "$relativePrefix/$nameWithoutExt,$size,$sha1,,,"
    }

    /**
     * Chuẩn hóa tên tệp Mod/Skin: loại bỏ ký tự đặc biệt, khoảng trắng và dấu phẩy,
     * đảm bảo an toàn tuyệt đối khi nạp vào hệ thống tập tin và định dạng Mount.
     */
    fun sanitizePakFileName(rawName: String): String {
        val nameWithoutExt = if (rawName.endsWith(".pak", ignoreCase = true)) {
            rawName.substring(0, rawName.length - 4)
        } else {
            rawName
        }
        val sanitized = nameWithoutExt
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')
        val finalBaseName = if (sanitized.isBlank()) "custom_mod_${System.currentTimeMillis()}" else sanitized
        return "$finalBaseName.pak"
    }

    /**
     * Phân tích nội dung tệp Mount (MountMod.txt / MountSkin.txt) thành danh sách InstalledModItem.
     */
    fun parseMountEntries(mountContent: String, isSkin: Boolean): List<InstalledModItem> {
        val items = mutableListOf<InstalledModItem>()
        for (rawLine in mountContent.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("::") || !line.startsWith("Resource/Base/")) continue
            val tokens = line.split(",")
            if (tokens.isNotEmpty()) {
                val fullPath = tokens[0]
                val baseName = fullPath.removePrefix("Resource/Base/")
                if (baseName.isNotBlank()) {
                    val size = tokens.getOrNull(1)?.toLongOrNull() ?: 0L
                    val sha1 = tokens.getOrNull(2) ?: ""
                    items.add(
                        InstalledModItem(
                            fileName = "$baseName.pak",
                            pakBaseName = baseName,
                            sizeBytes = size,
                            sha1 = sha1,
                            isSkin = isSkin
                        )
                    )
                }
            }
        }
        return items
    }

    /**
     * Phát hiện xung đột tài nguyên giữa các bản Mod/Skin đã cài đặt (cùng can thiệp 1 nhân vật/mục tiêu).
     */
    fun detectModConflicts(mods: List<InstalledModItem>): List<ModConflict> {
        val conflicts = mutableListOf<ModConflict>()
        val targetMap = mutableMapOf<String, MutableList<String>>()

        for (mod in mods) {
            val clean = mod.pakBaseName.replace(Regex("^(Mod_|Skin_|Pak_)", RegexOption.IGNORE_CASE), "")
            val parts = clean.split("_", "-", " ").filter { it.isNotBlank() }
            val key = if (parts.isNotEmpty() && parts[0].length >= 3) {
                parts[0].lowercase(Locale.ROOT)
            } else {
                clean.lowercase(Locale.ROOT)
            }
            targetMap.getOrPut(key) { mutableListOf() }.add(mod.fileName)
        }

        for ((target, fileNames) in targetMap) {
            if (fileNames.size > 1) {
                val capitalizedTarget = target.replaceFirstChar { it.uppercase() }
                conflicts.add(
                    ModConflict(
                        targetName = capitalizedTarget,
                        conflictingMods = fileNames,
                        description = "Cùng can thiệp mục tiêu [$capitalizedTarget]. Game sẽ ưu tiên file nằm sau."
                    )
                )
            }
        }
        return conflicts
    }

    /**
     * Cập nhật nội dung danh sách Mount giữa 2 khối đánh dấu ::Mount:: và ::Del::
     */
    fun updateMountContent(
        originalContent: String,
        newEntries: List<String>,
        removeKeywords: List<String> = emptyList()
    ): String {
        val lines = originalContent.lines()
        val retainedLines = mutableListOf<String>()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line == "::Mount::" || line == "::Del::") continue
            val shouldRemove = removeKeywords.any { kw -> line.contains(kw, ignoreCase = true) }
            if (!shouldRemove) {
                retainedLines.add(line)
            }
        }

        val allMounts = mutableListOf<String>()
        allMounts.addAll(retainedLines)
        for (entry in newEntries) {
            val cleanEntry = entry.trim()
            if (cleanEntry.isNotEmpty() && !allMounts.contains(cleanEntry)) {
                allMounts.add(cleanEntry)
            }
        }

        val sb = StringBuilder()
        sb.append("::Mount::\n")
        for (m in allMounts) {
            sb.append(m).append("\n")
        }
        sb.append("::Del::\n")
        return sb.toString()
    }

    /**
     * Bật / Tắt Kuro.Script.EnableCSharpEnv trong Engine.ini.
     * Khi disableCSharp = true, đặt Kuro.Script.EnableCSharpEnv=0 để game dùng runtime script truyền thống.
     */
    fun updateEngineIniCSharpEnv(content: String, disableCSharp: Boolean): String {
        val targetParam = "Kuro.Script.EnableCSharpEnv"
        val sectionHeader = "[/Script/Engine.Engine]"
        val lines = content.lines()
        val newLines = mutableListOf<String>()
        var found = false

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith(targetParam, ignoreCase = true)) {
                found = true
                if (disableCSharp) {
                    newLines.add("$targetParam=0")
                }
                // Nếu disableCSharp = false thì bỏ qua (xóa dòng này)
            } else {
                newLines.add(line)
            }
        }

        if (disableCSharp && !found) {
            val existingIdx = newLines.indexOfFirst {
                val t = it.trim()
                t.equals(sectionHeader, ignoreCase = true) || t.equals("[Script/Engine.Engine]", ignoreCase = true)
            }
            if (existingIdx != -1) {
                newLines.add(existingIdx + 1, "$targetParam=0")
            } else {
                if (newLines.isNotEmpty() && newLines.last().isNotBlank()) {
                    newLines.add("")
                }
                newLines.add(sectionHeader)
                newLines.add("$targetParam=0")
            }
        }

        return newLines.joinToString("\n").trimEnd() + "\n"
    }

    fun updateEngineIniScale(content: String, scale: Float): String {
        val sectionHeader = "[/Script/Engine.UserInterfaceSettings]"
        val scaleLine = String.format(Locale.US, "ApplicationScale=%.6f", scale)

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
            if (asset.name.startsWith("Font_", ignoreCase = true) ||
                asset.name.startsWith("WahuFont_", ignoreCase = true)
            ) {
                return@find false
            }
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

    internal suspend fun writeRemoteTextFile(
        remotePath: String,
        content: String,
        workDir: File?,
        tempName: String,
        commandRunner: suspend (String) -> ShellResult = { ShizukuManager.executeCommand(it) }
    ): ShellResult {
        if (workDir != null) {
            val tmpFile = File(workDir, tempName)
            return try {
                tmpFile.writeText(content, Charsets.UTF_8)
                commandRunner("cp -f \"${tmpFile.absolutePath}\" \"$remotePath\" && (chmod 664 \"$remotePath\" 2>/dev/null || true)")
            } finally {
                tmpFile.delete()
            }
        }
        val b64 = Base64.getEncoder().encodeToString(content.toByteArray(Charsets.UTF_8))
        return commandRunner("printf '%s' '$b64' | base64 -d > \"$remotePath\" && (chmod 664 \"$remotePath\" 2>/dev/null || true)")
    }

    suspend fun autoRepairGetAppsObbIfNeeded(
        commandRunner: suspend (String) -> ShellResult = { ShizukuManager.executeCommand(it) }
    ) {
        val pkg = GameDetector.activePackage
        val checkScript = "if [ ! -f \"${GameDetector.PAKS_PATH}/pakchunk0-Android_ASTC.pak\" ]; then " +
            "apkPath=\$(pm path $pkg 2>/dev/null | grep 'split_obbassets' | cut -d: -f2 | tr -d '\\r\\n'); " +
            "if [ -n \"\$apkPath\" ] && [ -f \"\$apkPath\" ]; then " +
            "tmpObb=\"/data/local/tmp/main_obb.tmp\"; " +
            "unzip -p \"\$apkPath\" assets/main.obb.png > \"\$tmpObb\" 2>/dev/null; " +
            "if [ -s \"\$tmpObb\" ]; then " +
            "unzip -o \"\$tmpObb\" -d \"${GameDetector.BASE_PATH}/\" >/dev/null 2>&1; " +
            "verCode=\$(dumpsys package $pkg 2>/dev/null | grep -m1 'versionCode=' | sed -n 's/.*versionCode=\\([0-9]*\\).*/\\1/p'); " +
            "if [ -n \"\$verCode\" ]; then " +
            "mkdir -p \"/storage/emulated/0/Android/obb/$pkg\"; " +
            "cp -f \"\$tmpObb\" \"/storage/emulated/0/Android/obb/$pkg/main.\${verCode}.$pkg.obb\" 2>/dev/null; " +
            "fi; " +
            "chmod -R 775 \"${GameDetector.BASE_PATH}/Client/Content\" 2>/dev/null; " +
            "fi; rm -f \"\$tmpObb\"; fi; fi"
        commandRunner(checkScript)
    }

    /**
     * Cài đặt Việt hóa & Phông chữ:
     * Khai thác đồng thời cả 2 cơ chế:
     * 1) Hotpatch Mount qua Kuro Resource System (Saved/Resources/<version>/Mount/ + Resource/Base/)
     * 2) Thư mục Unreal Engine mod (~mods)
     */
    suspend fun installPatch(
        context: Context,
        nameStyle: NameStyle,
        fontOption: FontOption = FontOption.BE_VIETNAM_PRO,
        fontScale: Float = 1.10f,
        disableCSharpEnv: Boolean = true,
        localPakUri: Uri? = null,
        commandRunner: suspend (String) -> ShellResult = { ShizukuManager.executeCommand(it) },
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val workDir = getWorkDir(context)
        val localPakFile = File(workDir, "patch_temp.pak")
        val localFontFile = File(workDir, "font_temp.pak")

        try {
            // 0. Buộc dừng game trước khi can thiệp tệp
            onProgress("1/6: Đang tạm dừng ứng dụng game...", -1f)
            commandRunner("am force-stop ${GameDetector.activePackage} >/dev/null 2>&1 || true")

            // 1. Chuẩn bị thư mục dữ liệu
            onProgress("2/6: Đang khởi tạo hệ thống thư mục nạp...", -1f)
            autoRepairGetAppsObbIfNeeded(commandRunner)

            // Tạo cả thư mục ~mods và Saved/Resources/<ver>
            val ver = GameDetector.activeVersion
            val hasVersionedResources = ver.isNotBlank()
            val resourceBasePath = GameDetector.getResourceBasePath(ver)
            val resourceMountPath = GameDetector.getResourceMountPath(ver)

            val prepCmd = buildString {
                append("mkdir -p \"${GameDetector.MODS_PATH}\" ")
                if (hasVersionedResources) {
                    append("\"$resourceBasePath\" \"$resourceMountPath\" ")
                }
                append("&& rm -rf \"${GameDetector.LEGACY_MODS_PATH}\"")
            }
            val prepResult = commandRunner(prepCmd)
            if (!prepResult.isSuccess) {
                onProgress("Lỗi tạo thư mục mod: ${prepResult.stderr.ifBlank { "Không thể ghi vào Android/data" }}", 0f)
                return@withContext false
            }

            // 2. Chuẩn bị gói dịch (.pak): ưu tiên tệp người dùng chọn -> GitHub Releases -> /sdcard/Download/
            var pakReady = false
            var releaseAssets: List<ReleaseAsset> = emptyList()

            if (localPakUri != null) {
                onProgress("3/6: Đang đọc gói dịch đã chọn từ máy...", -1f)
                try {
                    context.contentResolver.openInputStream(localPakUri)?.use { input ->
                        FileOutputStream(localPakFile).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                    pakReady = isValidPakFile(localPakFile)
                } catch (_: Exception) {
                    pakReady = false
                }
                if (!pakReady) {
                    onProgress("Lỗi: Tệp .pak đã chọn không hợp lệ hoặc không đọc được.", 0f)
                    return@withContext false
                }
            } else {
                onProgress("3/6: Đang kiểm tra bản dịch trên GitHub ($githubRepo)...", -1f)
                releaseAssets = fetchLatestReleaseAssets(githubRepo)
                if (releaseAssets.isEmpty() && githubRepo != FALLBACK_GITHUB_REPO) {
                    releaseAssets = fetchLatestReleaseAssets(FALLBACK_GITHUB_REPO)
                }

                val pakAsset = findMatchingPakAsset(releaseAssets, nameStyle)
                val downloadUrls = buildList {
                    if (pakAsset != null) add(pakAsset.downloadUrl)
                    add("$FALLBACK_RELEASE_URL/${nameStyle.targetFilename}")
                }

                for (url in downloadUrls) {
                    onProgress("Đang tải gói dịch (${nameStyle.displayName})...", 0f)
                    val ok = downloadFileWithProgress(url, localPakFile) { percent ->
                        onProgress("Đang tải dữ liệu: $percent%", percent / 100f)
                    }
                    if (ok && isValidPakFile(localPakFile)) {
                        pakReady = true
                        break
                    }
                }

                // Fallback ngoại tuyến: tìm tệp đã tải sẵn trong /storage/emulated/0/Download/
                if (!pakReady) {
                    onProgress("GitHub chưa có bản phát hành, đang tìm gói dịch trong thư mục Download...", -1f)
                    val candidates = localPakCandidateNames(nameStyle)
                    val searchScript = candidates.joinToString(" ") { "\"/storage/emulated/0/Download/$it\"" }
                    val findRes = commandRunner(
                        "for f in $searchScript; do if [ -s \"\$f\" ]; then echo \"\$f\"; break; fi; done"
                    )
                    val foundPath = findRes.stdout.lines().firstOrNull { it.isNotBlank() }?.trim()
                    if (!foundPath.isNullOrBlank()) {
                        val copyLocalRes = commandRunner("cp -f \"$foundPath\" \"${localPakFile.absolutePath}\"")
                        if (copyLocalRes.isSuccess && isValidPakFile(localPakFile)) {
                            pakReady = true
                        }
                    }
                }
            }

            if (!pakReady || !isValidPakFile(localPakFile)) {
                onProgress(
                    "Lỗi: Không tải được gói dịch từ GitHub (404) và chưa thấy ${nameStyle.targetFilename} trong Download. Hãy chọn tệp .pak thủ công trong Cấu hình.",
                    0f
                )
                return@withContext false
            }

            // 3. Tải / Chuẩn bị Font pak
            var fontFileReady = false
            if (fontOption.assetKeyword != null) {
                onProgress("Đang chuẩn bị phông chữ (${fontOption.displayName})...", -1f)
                try {
                    val assetList = context.assets.list("fonts") ?: emptyArray()
                    val bundledPak = assetList.find {
                        it.endsWith(".pak", ignoreCase = true) && it.contains(fontOption.assetKeyword, ignoreCase = true)
                    }
                    if (bundledPak != null) {
                        context.assets.open("fonts/$bundledPak").use { input ->
                            FileOutputStream(localFontFile).use { output -> input.copyTo(output) }
                        }
                        fontFileReady = isValidPakFile(localFontFile)
                    }
                } catch (_: Exception) {
                    fontFileReady = false
                }

                if (!fontFileReady) {
                    if (releaseAssets.isEmpty()) {
                        releaseAssets = fetchLatestReleaseAssets(githubRepo)
                    }
                    val fontAsset = findMatchingFontAsset(releaseAssets, fontOption)
                    val fontUrl = fontAsset?.downloadUrl ?: "$FALLBACK_RELEASE_URL/${fontOption.targetFilename}"
                    val ok = downloadFileWithProgress(fontUrl, localFontFile) { percent ->
                        onProgress("Đang tải phông chữ: $percent%", percent / 100f)
                    }
                    fontFileReady = ok && isValidPakFile(localFontFile)
                }

                if (!fontFileReady) {
                    onProgress("Lỗi: Không thể chuẩn bị gói phông chữ (${fontOption.displayName}).", 0f)
                    return@withContext false
                }
            }

            // 4. Nạp file PAK vào hệ thống:
            // a) Ghi vào Client/Content/Paks/~mods/
            // b) Ghi vào Saved/Resources/<version>/Resource/Base/ (nếu có version)
            onProgress("4/6: Đang nạp tệp bản dịch & phông chữ vào hệ thống game...", -1f)

            val cleanOldCmd = buildString {
                append("rm -f \"${GameDetector.MODS_PATH}/WuWaVH_\"*.pak \"${GameDetector.MODS_PATH}/WuWaVHEN_\"*.pak \"${GameDetector.MODS_PATH}/WuWaVHHanViet_\"*.pak \"${GameDetector.MODS_PATH}/WUWAMOD_\"*.pak")
                if (hasVersionedResources) {
                    append(" \"$resourceBasePath/WuWaVH\"*.pak \"$resourceBasePath/WUWAMOD_\"*.pak")
                }
            }
            commandRunner(cleanOldCmd)

            val targetPakName = nameStyle.targetFilename
            val copyModsRes = commandRunner(
                "cp -f \"${localPakFile.absolutePath}\" \"${GameDetector.MODS_PATH}/$targetPakName\" && test -s \"${GameDetector.MODS_PATH}/$targetPakName\""
            )
            if (!copyModsRes.isSuccess) {
                onProgress("Lỗi chép gói dịch vào ~mods: ${copyModsRes.stderr.ifBlank { "Không thể ghi tệp" }}", 0f)
                return@withContext false
            }

            if (hasVersionedResources) {
                val copyResBase = commandRunner(
                    "cp -f \"${localPakFile.absolutePath}\" \"$resourceBasePath/$targetPakName\" && test -s \"$resourceBasePath/$targetPakName\""
                )
                if (!copyResBase.isSuccess) {
                    onProgress("Lỗi chép gói dịch vào Resource/Base: ${copyResBase.stderr.ifBlank { "Không thể ghi tệp" }}", 0f)
                    return@withContext false
                }
            }

            // Sao chép hoặc dọn dẹp font
            val cleanFontCmd = buildString {
                append("rm -f \"${GameDetector.MODS_PATH}/WahuFont_\"*.pak \"${GameDetector.MODS_PATH}/Font_\"*.pak \"${GameDetector.MODS_PATH}/UTMAlexander_\"*.pak")
                if (hasVersionedResources) {
                    append(" \"$resourceBasePath/WahuFont_\"*.pak \"$resourceBasePath/Font_\"*.pak \"$resourceBasePath/UTMAlexander_\"*.pak")
                }
            }
            commandRunner(cleanFontCmd)

            if (fontFileReady && fontOption.assetKeyword != null) {
                val targetFontName = fontOption.targetFilename
                val copyFontMods = commandRunner(
                    "cp -f \"${localFontFile.absolutePath}\" \"${GameDetector.MODS_PATH}/$targetFontName\" && test -s \"${GameDetector.MODS_PATH}/$targetFontName\""
                )
                if (!copyFontMods.isSuccess) {
                    onProgress("Lỗi chép phông chữ vào ~mods: ${copyFontMods.stderr.ifBlank { "Không thể ghi tệp" }}", 0f)
                    return@withContext false
                }
                if (hasVersionedResources) {
                    val copyFontBase = commandRunner(
                        "cp -f \"${localFontFile.absolutePath}\" \"$resourceBasePath/$targetFontName\" && test -s \"$resourceBasePath/$targetFontName\""
                    )
                    if (!copyFontBase.isSuccess) {
                        onProgress("Lỗi chép phông chữ vào Resource/Base: ${copyFontBase.stderr.ifBlank { "Không thể ghi tệp" }}", 0f)
                        return@withContext false
                    }
                }
            }

            // 5. Cập nhật danh sách Mount của Kuro Games (chỉ cập nhật MountLang_en.txt và file ngôn ngữ đang tồn tại)
            if (hasVersionedResources) {
                onProgress("5/6: Đang thiết lập danh sách Mount (Kuro Hotpatch System)...", -1f)
                val mountEntries = mutableListOf<String>()
                mountEntries.add(generateMountEntry(localPakFile, "Resource/Base", targetPakName))
                if (fontFileReady && fontOption.assetKeyword != null) {
                    mountEntries.add(generateMountEntry(localFontFile, "Resource/Base", fontOption.targetFilename))
                }

                val optionalMountFiles = listOf("MountLang_zh.txt", "MountLang_ja.txt", "MountLang_ko.txt")
                val targetMountFiles = mutableListOf("MountLang_en.txt")
                for (optName in optionalMountFiles) {
                    val existsRes = commandRunner("test -f \"$resourceMountPath/$optName\"")
                    if (existsRes.isSuccess) {
                        targetMountFiles.add(optName)
                    }
                }

                for (mFileName in targetMountFiles) {
                    val mountFilePath = "$resourceMountPath/$mFileName"
                    val readResult = commandRunner("cat \"$mountFilePath\" 2>/dev/null")
                    val oldContent = if (readResult.isSuccess) readResult.stdout else ""

                    if (oldContent.isNotBlank()) {
                        commandRunner("if [ ! -f \"$mountFilePath$BACKUP_SUFFIX\" ]; then cp -f \"$mountFilePath\" \"$mountFilePath$BACKUP_SUFFIX\"; fi")
                    }

                    val newMountContent = updateMountContent(
                        oldContent,
                        mountEntries,
                        listOf("WuWaVH", "WUWAMOD", "_99_P", "_100_P", "Font_", "WahuFont", "patch_temp", "font_temp")
                    )

                    val writeMountRes = writeRemoteTextFile(
                        remotePath = mountFilePath,
                        content = newMountContent,
                        workDir = workDir,
                        tempName = "temp_$mFileName",
                        commandRunner = commandRunner
                    )
                    if (!writeMountRes.isSuccess) {
                        onProgress("Lỗi cập nhật $mFileName: ${writeMountRes.stderr}", 0f)
                        return@withContext false
                    }
                }
            } else {
                onProgress("5/6: Bỏ qua Kuro Mount (chưa thấy thư mục version), dùng ~mods...", -1f)
            }

            // 6. Cấu hình Engine.ini (Tỷ lệ chữ & Kuro.Script.EnableCSharpEnv=0)
            val percent = (fontScale * 100).toInt()
            onProgress("6/6: Đang áp dụng cỡ chữ ($percent%) & tối ưu engine...", -1f)
            try {
                commandRunner("mkdir -p \"${GameDetector.CONFIG_ANDROID_PATH}\"")
                val readIniResult = commandRunner("cat \"${GameDetector.ENGINE_INI_PATH}\" 2>/dev/null")
                var iniContent = if (readIniResult.isSuccess) readIniResult.stdout else ""

                iniContent = updateEngineIniScale(iniContent, fontScale)
                if (disableCSharpEnv) {
                    iniContent = updateEngineIniCSharpEnv(iniContent, true)
                    commandRunner("if [ -f \"${GameDetector.UE4_CMD_LINE_PATH}\" ]; then sed -i 's/-ForceEnableCSharpEnvironment//g' \"${GameDetector.UE4_CMD_LINE_PATH}\"; fi")
                }

                writeRemoteTextFile(
                    remotePath = GameDetector.ENGINE_INI_PATH,
                    content = iniContent,
                    workDir = workDir,
                    tempName = "Engine.ini",
                    commandRunner = commandRunner
                )
            } catch (_: Exception) {}

            // Cấp quyền đọc/ghi cho các tệp mod đã nạp (không chạm tệp gốc của game)
            val chmodCmd = buildString {
                append("chmod -R 777 \"${GameDetector.MODS_PATH}\" 2>/dev/null || true")
                if (hasVersionedResources) {
                    append("; chmod 664 \"$resourceBasePath/$targetPakName\" 2>/dev/null || true")
                    if (fontFileReady && fontOption.assetKeyword != null) {
                        append("; chmod 664 \"$resourceBasePath/${fontOption.targetFilename}\" 2>/dev/null || true")
                    }
                }
            }
            commandRunner(chmodCmd)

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
    ): Boolean = installPatch(
        context = context,
        nameStyle = nameStyle,
        fontOption = fontOption,
        fontScale = fontSizeScale.scaleValue,
        disableCSharpEnv = true,
        localPakUri = null,
        onProgress = onProgress
    )

    /**
     * Gỡ bỏ hoàn toàn bản dịch và khôi phục cài đặt gốc của game
     */
    suspend fun uninstallPatch(
        context: Context? = null,
        commandRunner: suspend (String) -> ShellResult = { ShizukuManager.executeCommand(it) },
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            onProgress("Đang khôi phục cài đặt gốc và dọn dẹp hệ thống...", -1f)
            val workDir = context?.let { getWorkDir(it) }

            // 1. Dừng game
            commandRunner("am force-stop ${GameDetector.activePackage} >/dev/null 2>&1 || true")

            // 2. Khôi phục cỡ chữ về chuẩn 1.0f và khôi phục môi trường C# trong Engine.ini
            try {
                val readIniResult = commandRunner("cat \"${GameDetector.ENGINE_INI_PATH}\" 2>/dev/null")
                if (readIniResult.isSuccess && readIniResult.stdout.isNotBlank()) {
                    var resetIni = resetEngineIniScale(readIniResult.stdout)
                    resetIni = updateEngineIniCSharpEnv(resetIni, false)
                    writeRemoteTextFile(
                        remotePath = GameDetector.ENGINE_INI_PATH,
                        content = resetIni,
                        workDir = workDir,
                        tempName = "Engine.ini",
                        commandRunner = commandRunner
                    )
                }
            } catch (_: Exception) {}

            // 3. Khôi phục danh sách Mount (khôi phục từ backup .orig_ngduong137 hoặc xóa entry)
            val ver = GameDetector.activeVersion
            val resourceBasePath = GameDetector.getResourceBasePath(ver)
            val resourceMountPath = GameDetector.getResourceMountPath(ver)

            val mountFiles = listOf("MountLang_en.txt", "MountLang_zh.txt", "MountLang_ja.txt", "MountLang_ko.txt")
            for (mFileName in mountFiles) {
                val mountFilePath = "$resourceMountPath/$mFileName"
                val backupFilePath = "$mountFilePath$BACKUP_SUFFIX"

                val restoreCmd = "if [ -f \"$backupFilePath\" ]; then cp -f \"$backupFilePath\" \"$mountFilePath\" && rm -f \"$backupFilePath\"; " +
                    "else if [ -f \"$mountFilePath\" ]; then " +
                    "sed -i '/WuWaVH/d; /WUWAMOD/d; /_99_P/d; /_100_P/d; /Font_/d; /WahuFont/d; /patch_temp/d; /font_temp/d' \"$mountFilePath\"; " +
                    "fi; fi"
                commandRunner(restoreCmd)
            }
            commandRunner("rm -f \"$resourceMountPath/MountVH.txt\" \"$resourceMountPath/MountVH.txt$BACKUP_SUFFIX\"")

            // 4. Xóa tệp pak Việt hóa và Font trong cả Resource/Base và ~mods
            val rmCmd = "rm -rf \"${GameDetector.MODS_PATH}\" \"${GameDetector.LEGACY_MODS_PATH}\" " +
                "&& rm -f \"$resourceBasePath/WuWaVH\"*.pak \"$resourceBasePath/WUWAMOD_\"*.pak \"$resourceBasePath/WahuFont_\"*.pak \"$resourceBasePath/Font_\"*.pak \"$resourceBasePath/UTMAlexander_\"*.pak"
            val rmRes = commandRunner(rmCmd)
            if (!rmRes.isSuccess) {
                onProgress("Lỗi dọn dẹp tệp mod: ${rmRes.stderr}", 0f)
                return@withContext false
            }

            onProgress("Đã gỡ bỏ bản dịch hoàn toàn. Game đã quay lại ngôn ngữ và cỡ chữ gốc!", 1f)
            true
        } catch (e: Exception) {
            onProgress("Lỗi: ${e.localizedMessage}", 0f)
            false
        }
    }

    /**
     * Cài đặt một Mod hoặc Skin nhân vật tùy chọn vào game
     */
    suspend fun installModOrSkin(
        pakFile: File,
        isSkin: Boolean = false,
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!pakFile.exists() || pakFile.length() == 0L) {
                onProgress("Lỗi: Tệp Mod/Skin không hợp lệ.", 0f)
                return@withContext false
            }

            val safeFileName = sanitizePakFileName(pakFile.name)
            val pakNameWithoutExt = safeFileName.removeSuffix(".pak")

            onProgress("Đang nạp ${if (isSkin) "Skin" else "Mod"} [$safeFileName] vào game...", -1f)
            ShizukuManager.executeCommand("am force-stop ${GameDetector.activePackage} >/dev/null 2>&1 || true")

            val ver = GameDetector.activeVersion
            val resourceBasePath = GameDetector.getResourceBasePath(ver)
            val resourceMountPath = GameDetector.getResourceMountPath(ver)

            ShizukuManager.executeCommand("mkdir -p \"$resourceBasePath\" \"$resourceMountPath\" \"${GameDetector.MODS_PATH}\"")

            // Sao chép vào Resource/Base và ~mods
            ShizukuManager.executeCommand("cp -f \"${pakFile.absolutePath}\" \"$resourceBasePath/$safeFileName\"")
            ShizukuManager.executeCommand("cp -f \"${pakFile.absolutePath}\" \"${GameDetector.MODS_PATH}/$safeFileName\"")

            // Tạo entry Mount
            val size = pakFile.length()
            val sha1 = calculateSha1(pakFile)
            val mountEntry = "Resource/Base/$pakNameWithoutExt,$size,$sha1,,,"
            val mountFileName = if (isSkin) "MountSkin.txt" else "MountMod.txt"
            val mountFilePath = "$resourceMountPath/$mountFileName"

            val readResult = ShizukuManager.executeCommand("cat \"$mountFilePath\" 2>/dev/null")
            val oldContent = if (readResult.isSuccess) readResult.stdout else ""

            val newContent = updateMountContent(oldContent, listOf(mountEntry), listOf(pakNameWithoutExt))

            writeRemoteTextFile(
                remotePath = mountFilePath,
                content = newContent,
                workDir = null,
                tempName = "mount.txt"
            )

            // Tự động đảm bảo tắt CSharpEnv nếu là mod kịch bản
            if (!isSkin) {
                val readIni = ShizukuManager.executeCommand("cat \"${GameDetector.ENGINE_INI_PATH}\" 2>/dev/null")
                val curIni = if (readIni.isSuccess) readIni.stdout else ""
                val updatedIni = updateEngineIniCSharpEnv(curIni, true)
                writeRemoteTextFile(
                    remotePath = GameDetector.ENGINE_INI_PATH,
                    content = updatedIni,
                    workDir = null,
                    tempName = "Engine.ini"
                )
            }

            ShizukuManager.executeCommand("chmod -R 777 \"${GameDetector.MODS_PATH}\" 2>/dev/null || true; chmod 664 \"$resourceBasePath/$safeFileName\" 2>/dev/null || true")
            onProgress("Cài đặt ${if (isSkin) "Skin" else "Mod"} thành công!", 1f)
            true
        } catch (e: Exception) {
            onProgress("Lỗi cài mod: ${e.localizedMessage}", 0f)
            false
        }
    }

    /**
     * Gỡ bỏ toàn bộ Mod hoặc Skin
     */
    suspend fun uninstallMods(
        isSkin: Boolean = false,
        onProgress: (status: String, progressPercent: Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            onProgress("Đang gỡ bỏ toàn bộ ${if (isSkin) "Skin" else "Mod"}...", -1f)
            ShizukuManager.executeCommand("am force-stop ${GameDetector.activePackage} >/dev/null 2>&1 || true")

            val ver = GameDetector.activeVersion
            val resourceBasePath = GameDetector.getResourceBasePath(ver)
            val resourceMountPath = GameDetector.getResourceMountPath(ver)
            val mountFileName = if (isSkin) "MountSkin.txt" else "MountMod.txt"
            val mountFilePath = "$resourceMountPath/$mountFileName"

            // Đọc các file pak được ghi trong file mount để xóa sạch
            val readResult = ShizukuManager.executeCommand("cat \"$mountFilePath\" 2>/dev/null")
            if (readResult.isSuccess && readResult.stdout.isNotBlank()) {
                val lines = readResult.stdout.lines()
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("Resource/Base/")) {
                        val pakBaseName = trimmed.split(",")[0].removePrefix("Resource/Base/")
                        ShizukuManager.executeCommand("rm -f \"$resourceBasePath/$pakBaseName.pak\" \"${GameDetector.MODS_PATH}/$pakBaseName.pak\"")
                    }
                }
            }

            // Xóa file mount
            ShizukuManager.executeCommand("rm -f \"$mountFilePath\"")

            onProgress("Đã gỡ bỏ toàn bộ ${if (isSkin) "Skin" else "Mod"} thành công!", 1f)
            true
        } catch (e: Exception) {
            onProgress("Lỗi gỡ mod: ${e.localizedMessage}", 0f)
            false
        }
    }

    /**
     * Bật hoặc tắt môi trường C# của Kuro Games trong Engine.ini (Kuro.Script.EnableCSharpEnv=0)
     */
    suspend fun toggleCSharpEnv(
        disable: Boolean,
        onProgress: (status: String) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val readIni = ShizukuManager.executeCommand("cat \"${GameDetector.ENGINE_INI_PATH}\" 2>/dev/null")
            val curIni = if (readIni.isSuccess) readIni.stdout else ""
            val updatedIni = updateEngineIniCSharpEnv(curIni, disable)
            val writeRes = writeRemoteTextFile(
                remotePath = GameDetector.ENGINE_INI_PATH,
                content = updatedIni,
                workDir = null,
                tempName = "Engine.ini"
            )
            if (!writeRes.isSuccess) {
                onProgress("Lỗi cập nhật Engine.ini: ${writeRes.stderr}")
                return@withContext false
            }
            onProgress(if (disable) "Đã tắt C# Runtime (Kuro.Script.EnableCSharpEnv=0)" else "Đã khôi phục C# Runtime mặc định")
            true
        } catch (e: Exception) {
            onProgress("Lỗi cập nhật Engine.ini: ${e.localizedMessage}")
            false
        }
    }

    /**
     * Lấy danh sách các Mod hoặc Skin đã cài đặt trong hệ thống Mount.
     */
    suspend fun getInstalledMods(isSkin: Boolean): List<InstalledModItem> = withContext(Dispatchers.IO) {
        val ver = GameDetector.activeVersion
        val resourceMountPath = GameDetector.getResourceMountPath(ver)
        val mountFileName = if (isSkin) "MountSkin.txt" else "MountMod.txt"
        val mountFilePath = "$resourceMountPath/$mountFileName"
        val result = ShizukuManager.executeCommand("cat \"$mountFilePath\" 2>/dev/null")
        if (result.isSuccess && result.stdout.isNotBlank()) {
            parseMountEntries(result.stdout, isSkin)
        } else {
            emptyList()
        }
    }

    /**
     * Lấy toàn bộ danh sách cả Mod và Skin đã cài đặt.
     */
    suspend fun getAllInstalledMods(): List<InstalledModItem> = withContext(Dispatchers.IO) {
        val mods = getInstalledMods(isSkin = false)
        val skins = getInstalledMods(isSkin = true)
        mods + skins
    }

    /**
     * Gỡ bỏ một tệp Mod hoặc Skin cụ thể khỏi hệ thống Mount và thư mục tệp.
     */
    suspend fun uninstallSingleMod(
        item: InstalledModItem,
        onProgress: (status: String) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            onProgress("Đang gỡ bỏ [${item.fileName}]...")
            val ver = GameDetector.activeVersion
            val resourceBasePath = GameDetector.getResourceBasePath(ver)
            val resourceMountPath = GameDetector.getResourceMountPath(ver)
            val mountFileName = if (item.isSkin) "MountSkin.txt" else "MountMod.txt"
            val mountFilePath = "$resourceMountPath/$mountFileName"

            val readResult = ShizukuManager.executeCommand("cat \"$mountFilePath\" 2>/dev/null")
            if (readResult.isSuccess && readResult.stdout.isNotBlank()) {
                val newContent = updateMountContent(readResult.stdout, emptyList(), listOf(item.pakBaseName))
                writeRemoteTextFile(
                    remotePath = mountFilePath,
                    content = newContent,
                    workDir = null,
                    tempName = "mount.txt"
                )
            }

            ShizukuManager.executeCommand("rm -f \"$resourceBasePath/${item.fileName}\" \"${GameDetector.MODS_PATH}/${item.fileName}\"")
            onProgress("Đã gỡ bỏ [${item.fileName}] thành công!")
            true
        } catch (e: Exception) {
            onProgress("Lỗi gỡ [${item.fileName}]: ${e.localizedMessage}")
            false
        }
    }

    /**
     * Kiểm tra trạng thái thực tế của Kuro.Script.EnableCSharpEnv trong Engine.ini.
     */
    suspend fun isCSharpEnvDisabled(): Boolean = withContext(Dispatchers.IO) {
        try {
            val readIni = ShizukuManager.executeCommand("cat \"${GameDetector.ENGINE_INI_PATH}\" 2>/dev/null")
            if (readIni.isSuccess && readIni.stdout.isNotBlank()) {
                readIni.stdout.lines().any { line ->
                    line.trim().equals("Kuro.Script.EnableCSharpEnv=0", ignoreCase = true)
                }
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    // Lấy danh sách link tải assets từ GitHub Releases API (ZDUONGZ/WuWa_VietHoa)
    private fun fetchLatestReleaseAssets(repo: String): List<ReleaseAsset> {
        val list = mutableListOf<ReleaseAsset>()
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            conn = URL(apiUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "WuWa-VietHoa-Mobile-ngduong137")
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
        } finally {
            conn?.disconnect()
        }
        return list
    }

    // Tải tệp hỗ trợ theo dõi phần trăm tiến trình
    private fun downloadFileWithProgress(
        urlStr: String,
        outputFile: File,
        onProgress: (percent: Int) -> Unit
    ): Boolean {
        var currentUrl = urlStr
        var redirectCount = 0
        val maxRedirects = 5

        while (redirectCount < maxRedirects) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(currentUrl)
                conn = url.openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.setRequestProperty("User-Agent", "WuWa-VietHoa-Mobile-ngduong137")

                val status = conn.responseCode
                if (status == HttpURLConnection.HTTP_MOVED_TEMP ||
                    status == HttpURLConnection.HTTP_MOVED_PERM ||
                    status == 307 || status == 308
                ) {
                    val newUrl = conn.getHeaderField("Location")
                    if (!newUrl.isNullOrEmpty()) {
                        currentUrl = newUrl
                        redirectCount++
                        conn.disconnect()
                        continue
                    }
                }

                if (status == HttpURLConnection.HTTP_OK) {
                    val totalSize = conn.contentLengthLong
                    conn.inputStream.use { input ->
                        FileOutputStream(outputFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var bytesRead: Int
                            var downloaded: Long = 0
                            var lastPercent = -1

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloaded += bytesRead
                                if (totalSize > 0) {
                                    val percent = ((downloaded * 100) / totalSize).toInt()
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                        }
                    }
                    return true
                }
                return false
            } catch (_: Exception) {
                return false
            } finally {
                conn?.disconnect()
            }
        }
        return false
    }
}
