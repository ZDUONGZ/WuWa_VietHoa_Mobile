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
    
    // Đường dẫn gốc của dữ liệu game trên Android (Unreal Engine 4)
    val BASE_PATH get() = "/storage/emulated/0/Android/data/$activePackage/files/UE4Game/Client"
    val PAKS_PATH get() = "$BASE_PATH/Client/Content/Paks"
    
    // Thư mục mod chuẩn của Unreal Engine là ~mods
    val MODS_PATH get() = "$PAKS_PATH/~mods"
    
    // Thư mục mod cũ để tương thích ngược và dọn dẹp
    val LEGACY_MODS_PATH get() = "$PAKS_PATH/~WuWaMods"
    
    val RESOURCES_PATH get() = "$BASE_PATH/Client/Saved/Resources"
    val CONFIG_ANDROID_PATH get() = "$BASE_PATH/Client/Saved/Config/Android"
    val ENGINE_INI_PATH get() = "$CONFIG_ANDROID_PATH/Engine.ini"

    fun parseStatusTokens(tokens: List<String>): GameStatus {
        if (tokens.size >= 3 && tokens[0] != "none") {
            activePackage = tokens[0]
            val version = if (tokens.size >= 4 && tokens[3] != "none") tokens[3] else ""
            return GameStatus(
                isInstalled = true,
                hasDownloadedData = tokens[1] == "1",
                basePath = BASE_PATH,
                isPatched = tokens[2] == "1",
                detectedVersion = version
            )
        }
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
            append("v=\$(ls \"\$base/Client/Saved/Resources\" 2>/dev/null | grep -E '^[0-9]+\\.[0-9]+\\.[0-9]+$' | sort | tail -n 1); ")
            append("if [ -n \"\$v\" ]; then res=1; ver=\"\$v\"; else res=1; fi; ")
            append("fi; ")
            append("if [ -d \"\$base/Client/Content/Paks/~mods\" ] && [ \$(ls \"\$base/Client/Content/Paks/~mods\"/*.pak 2>/dev/null | wc -l) -gt 0 ]; then pat=1; fi; ")
            append("if [ -d \"\$base/Client/Content/Paks/~WuWaMods\" ] && [ \$(ls \"\$base/Client/Content/Paks/~WuWaMods\"/*.pak 2>/dev/null | wc -l) -gt 0 ]; then pat=1; fi; ")
            append("echo \"\$pkg \$res \$pat \$ver\"; exit 0; ")
            append("fi; done; echo \"none 0 0 none\"")
        }

        val result = commandRunner(checkScript)
        val tokens = result.stdout.trim().split("\\s+".toRegex())
        return parseStatusTokens(tokens)
    }
}
