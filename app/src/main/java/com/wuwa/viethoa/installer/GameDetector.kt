package com.wuwa.viethoa.installer

import com.wuwa.viethoa.shizuku.ShizukuManager

data class GameStatus(
    val isInstalled: Boolean,
    val hasDownloadedData: Boolean,
    val basePath: String,
    val isPatched: Boolean,
    val detectedVersion: String = ""
)

object GameDetector {
    val SUPPORTED_PACKAGES = listOf(
        "com.kurogame.wutheringwaves.global",
        "com.kurogame.wutheringwaves.bilibili",
        "com.kurogame.wutheringwaves"
    )
    var activePackage: String = SUPPORTED_PACKAGES[0]
    var activeVersion: String = ""

    // Đường dẫn gốc của dữ liệu game trên Android (Unreal Engine 4)
    val BASE_PATH get() = "/storage/emulated/0/Android/data/$activePackage/files/UE4Game/Client"
    val PAKS_PATH get() = "$BASE_PATH/Client/Content/Paks"

    // Thư mục mod truyền thống của Unreal Engine (~mods)
    val MODS_PATH get() = "$PAKS_PATH/~mods"
    val LEGACY_MODS_PATH get() = "$PAKS_PATH/~WuWaMods"

    // Thư mục Hotpatch Resources của Kuro Games
    val RESOURCES_PATH get() = "$BASE_PATH/Client/Saved/Resources"
    fun getResourceBasePath(version: String = activeVersion): String =
        if (version.isNotBlank()) "$RESOURCES_PATH/$version/Resource/Base" else "$RESOURCES_PATH/Resource/Base"
    fun getResourceMountPath(version: String = activeVersion): String =
        if (version.isNotBlank()) "$RESOURCES_PATH/$version/Mount" else "$RESOURCES_PATH/Mount"

    val CONFIG_ANDROID_PATH get() = "$BASE_PATH/Client/Saved/Config/Android"
    val ENGINE_INI_PATH get() = "$CONFIG_ANDROID_PATH/Engine.ini"
    val UE4_CMD_LINE_PATH get() = "$BASE_PATH/UE4CommandLine.txt"

    fun parseStatusTokens(tokens: List<String>): GameStatus {
        if (tokens.isNotEmpty() && tokens[0] != "none") {
            activePackage = tokens[0]
            val hasData = tokens.getOrNull(1) == "1"
            val patched = tokens.getOrNull(2) == "1"
            val version = if (tokens.size >= 4 && tokens[3] != "none") tokens[3] else ""
            activeVersion = version
            return GameStatus(
                isInstalled = true,
                hasDownloadedData = hasData,
                basePath = BASE_PATH,
                isPatched = patched,
                detectedVersion = version
            )
        }
        activeVersion = ""
        return GameStatus(
            isInstalled = false,
            hasDownloadedData = false,
            basePath = BASE_PATH,
            isPatched = false,
            detectedVersion = ""
        )
    }

    suspend fun checkStatus(
        commandRunner: suspend (String) -> com.wuwa.viethoa.shizuku.ShellResult = { ShizukuManager.executeCommand(it) }
    ): GameStatus {
        if (!ShizukuManager.hasPermission()) {
            return GameStatus(
                isInstalled = false,
                hasDownloadedData = false,
                basePath = BASE_PATH,
                isPatched = false
            )
        }

        val checkScript = buildString {
            append("for pkg in ${SUPPORTED_PACKAGES.joinToString(" ")}; do ")
            append("base=\"/storage/emulated/0/Android/data/\$pkg/files/UE4Game/Client\"; ")
            append("if [ -d \"\$base\" ]; then ")
            append("res=0; pat=0; ver=\"none\"; ")
            append("if [ -d \"\$base/Client/Saved/Resources\" ]; then ")
            append("v=\$(find \"\$base/Client/Saved/Resources\" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | grep -E '/[0-9]+\\.[0-9]+\\.[0-9]+$' | sort | tail -n 1 | awk -F'/' '{print \$NF}'); ")
            append("if [ -n \"\$v\" ]; then res=1; ver=\"\$v\"; else res=1; fi; ")
            append("fi; ")
            // Kiểm tra mod/VH trong ~mods
            append("if [ -d \"\$base/Client/Content/Paks/~mods\" ] && [ \$(ls \"\$base/Client/Content/Paks/~mods\"/*.pak 2>/dev/null | wc -l) -gt 0 ]; then pat=1; fi; ")
            append("if [ -d \"\$base/Client/Content/Paks/~WuWaMods\" ] && [ \$(ls \"\$base/Client/Content/Paks/~WuWaMods\"/*.pak 2>/dev/null | wc -l) -gt 0 ]; then pat=1; fi; ")
            // Kiểm tra qua cơ chế Mount của Kuro (MountLang, MountVH, MountMod, MountSkin)
            append("if [ \"\$ver\" != \"none\" ]; then ")
            append("mountDir=\"\$base/Client/Saved/Resources/\$ver/Mount\"; ")
            append("if [ -d \"\$mountDir\" ]; then ")
            append("if grep -q -E 'WuWaVH|WUWAMOD|Font_|_100_P|_99_P' \"\$mountDir\"/Mount*.txt 2>/dev/null; then pat=1; fi; ")
            append("fi; ")
            append("fi; ")
            append("echo \"\$pkg \$res \$pat \$ver\"; exit 0; ")
            append("fi; done; echo \"none 0 0 none\"")
        }

        val result = commandRunner(checkScript)
        val tokens = result.stdout.trim().split("\\s+".toRegex())
        return parseStatusTokens(tokens)
    }
}
