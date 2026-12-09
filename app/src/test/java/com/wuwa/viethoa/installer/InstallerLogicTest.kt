package com.wuwa.viethoa.installer

import com.wuwa.viethoa.shizuku.ShellResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class InstallerLogicTest {

    @Test
    fun testParseStatusTokensValid() {
        val tokens = listOf("com.kurogame.wutheringwaves.global", "1", "1", "3.7.0")
        val status = GameDetector.parseStatusTokens(tokens)

        assertTrue(status.isInstalled)
        assertTrue(status.hasDownloadedData)
        assertTrue(status.isPatched)
        assertEquals("3.7.0", status.detectedVersion)
        assertEquals("com.kurogame.wutheringwaves.global", GameDetector.activePackage)
    }

    @Test
    fun testParseStatusTokens3TokensLegacy() {
        val tokens = listOf("com.kurogame.wutheringwaves.global", "1", "1")
        val status = GameDetector.parseStatusTokens(tokens)

        assertTrue(status.isInstalled)
        assertTrue(status.hasDownloadedData)
        assertTrue(status.isPatched)
        assertEquals("", status.detectedVersion)
    }

    @Test
    fun testParseStatusTokensUninstalled() {
        val tokens = listOf("none", "0", "0", "none")
        val status = GameDetector.parseStatusTokens(tokens)

        assertEquals(false, status.isInstalled)
        assertEquals(false, status.hasDownloadedData)
        assertEquals(false, status.isPatched)
        assertEquals("", status.detectedVersion)
    }

    @Test
    fun testModsPathStandardUnrealEngine() {
        assertTrue(GameDetector.MODS_PATH.endsWith("/Content/Paks/~mods"))
        assertTrue(GameDetector.LEGACY_MODS_PATH.endsWith("/Content/Paks/~WuWaMods"))
    }

    @Test
    fun testFindMatchingPakAssetDoesNotFalsePositiveOnClientOrContent() {
        val dummyAssets = listOf(
            ReleaseAsset("WuWa_Client_Patch.pak", "http://example.com/client.pak", 1000),
            ReleaseAsset("WuWaVHEN_99_P.pak", "http://example.com/en.pak", 2000),
            ReleaseAsset("WuWaVHHanViet_99_P.pak", "http://example.com/hanviet.pak", 3000)
        )

        val enMatch = PatchInstaller.findMatchingPakAsset(dummyAssets, NameStyle.ENGLISH)
        assertNotNull(enMatch)
        assertEquals("WuWaVHEN_99_P.pak", enMatch?.name)

        val hvMatch = PatchInstaller.findMatchingPakAsset(dummyAssets, NameStyle.HAN_VIET)
        assertNotNull(hvMatch)
        assertEquals("WuWaVHHanViet_99_P.pak", hvMatch?.name)
    }

    @Test
    fun testFindMatchingPakAssetMatchesWuWaVHENAndWUWAMOD() {
        val assets1 = listOf(ReleaseAsset("WuWaVHEN_99_P.pak", "http://example.com/vhen.pak", 2000))
        assertEquals("WuWaVHEN_99_P.pak", PatchInstaller.findMatchingPakAsset(assets1, NameStyle.ENGLISH)?.name)

        val assets2 = listOf(ReleaseAsset("WUWAMOD_99_P.pak", "http://example.com/mod.pak", 2000))
        assertEquals("WUWAMOD_99_P.pak", PatchInstaller.findMatchingPakAsset(assets2, NameStyle.ENGLISH)?.name)
    }

    @Test
    fun testFindMatchingFontAssetDistinguishesGloriaAndMontserrat() {
        val dummyAssets = listOf(
            ReleaseAsset("Font_Gloria_100_P.pak", "http://example.com/gloria.pak", 1000),
            ReleaseAsset("Font_BeVietnamPro_100_P.pak", "http://example.com/bevietnam.pak", 2000),
            ReleaseAsset("Font_Montserrat_100_P.pak", "http://example.com/montserrat.pak", 3000)
        )

        val beVietnamMatch = PatchInstaller.findMatchingFontAsset(dummyAssets, FontOption.BE_VIETNAM_PRO)
        assertNotNull(beVietnamMatch)
        assertEquals("Font_BeVietnamPro_100_P.pak", beVietnamMatch?.name)

        val gloriaMatch = PatchInstaller.findMatchingFontAsset(dummyAssets, FontOption.SVN_GLORIA)
        assertNotNull(gloriaMatch)
        assertEquals("Font_Gloria_100_P.pak", gloriaMatch?.name)

        val montserratMatch = PatchInstaller.findMatchingFontAsset(dummyAssets, FontOption.MONTSERRAT)
        assertNotNull(montserratMatch)
        assertEquals("Font_Montserrat_100_P.pak", montserratMatch?.name)

        val noneMatch = PatchInstaller.findMatchingFontAsset(dummyAssets, FontOption.NONE)
        assertNull(noneMatch)
    }

    @Test
    fun testFontSizeScaleProperties() {
        assertEquals(0.90f, FontSizeScale.COMPACT.scaleValue, 0.001f)
        assertEquals(1.00f, FontSizeScale.STANDARD.scaleValue, 0.001f)
        assertEquals(1.10f, FontSizeScale.MEDIUM_LARGE.scaleValue, 0.001f)
        assertEquals(1.20f, FontSizeScale.LARGE.scaleValue, 0.001f)
        assertEquals(1.30f, FontSizeScale.EXTRA_LARGE.scaleValue, 0.001f)
    }

    @Test
    fun testUpdateEngineIniScale_EmptyContent() {
        val result = PatchInstaller.updateEngineIniScale("", 1.10f)
        assertTrue(result.contains("[/Script/Engine.UserInterfaceSettings]"))
        assertTrue(result.contains("ApplicationScale=1.100000"))
    }

    @Test
    fun testUpdateEngineIniScale_ExistingSectionReplacesScale() {
        val existing = """
            [SystemSettings]
            r.MobileContentScaleFactor=1.0

            [/Script/Engine.UserInterfaceSettings]
            ApplicationScale=1.000000

            [/Script/Engine.Engine]
            bSmoothFrameRate=true
        """.trimIndent()
        val result = PatchInstaller.updateEngineIniScale(existing, 1.20f)
        assertTrue(result.contains("ApplicationScale=1.200000"))
        assertTrue(!result.contains("ApplicationScale=1.000000"))
        assertTrue(result.contains("bSmoothFrameRate=true"))
        assertTrue(result.contains("r.MobileContentScaleFactor=1.0"))
    }

    @Test
    fun testUpdateEngineIniScale_ExistingSectionWithoutScaleLine() {
        val existing = """
            [/Script/Engine.UserInterfaceSettings]
            DummyKey=123

            [/Script/Engine.Engine]
            bSmoothFrameRate=true
        """.trimIndent()
        val result = PatchInstaller.updateEngineIniScale(existing, 1.15f)
        assertTrue(result.contains("[/Script/Engine.UserInterfaceSettings]"))
        assertTrue(result.contains("ApplicationScale=1.150000"))
        assertTrue(result.contains("DummyKey=123"))
    }

    @Test
    fun testResetEngineIniScale() {
        val existing = """
            [/Script/Engine.UserInterfaceSettings]
            ApplicationScale=1.300000
        """.trimIndent()
        val result = PatchInstaller.resetEngineIniScale(existing)
        assertTrue(result.contains("ApplicationScale=1.000000"))
        assertTrue(!result.contains("ApplicationScale=1.300000"))
    }

    @Test
    fun testCalculateSha1AndGenerateMountEntry() {
        val temp = File.createTempFile("WuWaVH_Test", ".pak")
        try {
            temp.writeText("WuWaVietHoaTestContent", Charsets.UTF_8)
            val sha1 = PatchInstaller.calculateSha1(temp)
            assertEquals(40, sha1.length)
            assertEquals(sha1.lowercase(), sha1)

            val entry = PatchInstaller.generateMountEntry(temp, "Resource/Base")
            val baseName = temp.name.removeSuffix(".pak")
            assertTrue(entry.startsWith("Resource/Base/$baseName,${temp.length()},$sha1"))
            assertTrue(entry.endsWith(",,,"))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun testUpdateMountContent_EmptyOldContent() {
        val entry1 = "Resource/Base/WuWaVHEN_99_P,12345,abcdef0123456789abcdef0123456789abcdef01,,,"
        val result = PatchInstaller.updateMountContent("", listOf(entry1), listOf("WuWaVHEN_99_P"))
        assertTrue(result.contains("::Mount::"))
        assertTrue(result.contains(entry1))
        assertTrue(result.contains("::Del::"))
    }

    @Test
    fun testUpdateMountContent_ReplaceExistingAndPreserveOthers() {
        val initialContent = """
            ::Mount::
            Resource/Base/OriginalPak,100,aaa,,,
            Resource/Base/WuWaVHEN_99_P,200,bbb,,,
            ::Del::
        """.trimIndent()

        val newEntry = "Resource/Base/WuWaVHEN_99_P,500,ccc,,,"
        val result = PatchInstaller.updateMountContent(
            initialContent,
            listOf(newEntry),
            listOf("WuWaVHEN_99_P")
        )

        assertTrue(result.contains("Resource/Base/OriginalPak,100,aaa,,,"))
        assertTrue(result.contains("Resource/Base/WuWaVHEN_99_P,500,ccc,,,"))
        assertTrue(!result.contains("bbb"))
    }

    @Test
    fun testUpdateEngineIniCSharpEnv() {
        val emptyIni = ""
        val disabled = PatchInstaller.updateEngineIniCSharpEnv(emptyIni, disableCSharp = true)
        assertTrue(disabled.contains("[/Script/Engine.Engine]"))
        assertTrue(disabled.contains("Kuro.Script.EnableCSharpEnv=0"))

        val withExistingSection = "[/Script/Engine.Engine]\nNetClientTicksPerSecond=60\n"
        val inserted = PatchInstaller.updateEngineIniCSharpEnv(withExistingSection, disableCSharp = true)
        assertEquals(1, Regex("\\[/Script/Engine\\.Engine\\]").findAll(inserted).count())
        assertTrue(inserted.contains("Kuro.Script.EnableCSharpEnv=0"))

        val enabled = PatchInstaller.updateEngineIniCSharpEnv(disabled, disableCSharp = false)
        assertTrue(!enabled.contains("Kuro.Script.EnableCSharpEnv=0"))
    }

    @Test
    fun testFindMatchingPakAssetExcludesFontPaks() {
        val assets = listOf(
            ReleaseAsset("Font_EN_100_P.pak", "http://example.com/font_en.pak", 1000),
            ReleaseAsset("WahuFont_EN_100_P.pak", "http://example.com/wahu_en.pak", 1000),
            ReleaseAsset("WuWaVHEN_99_P.pak", "http://example.com/text_en.pak", 2000)
        )
        val matched = PatchInstaller.findMatchingPakAsset(assets, NameStyle.ENGLISH)
        assertNotNull(matched)
        assertEquals("WuWaVHEN_99_P.pak", matched?.name)
    }

    @Test
    fun testIsValidPakFileRejectsInvalidAndAcceptsBundledFontPaks() {
        val fakeHtml = File.createTempFile("fake_404", ".pak")
        try {
            fakeHtml.writeText("<html><body>404 Not Found</body></html>", Charsets.UTF_8)
            assertFalse(PatchInstaller.isValidPakFile(fakeHtml))
        } finally {
            fakeHtml.delete()
        }

        val bundledFontsDir = File("app/src/main/assets/fonts")
        if (bundledFontsDir.exists()) {
            val expectedPaks = listOf(
                "Font_BeVietnamPro_100_P.pak",
                "Font_Gloria_100_P.pak",
                "Font_Montserrat_100_P.pak"
            )
            for (pakName in expectedPaks) {
                val pakFile = File(bundledFontsDir, pakName)
                assertTrue("Missing bundled font pak: $pakName", pakFile.exists())
                assertTrue("Invalid bundled font pak: $pakName", PatchInstaller.isValidPakFile(pakFile))
            }
        }
    }

    @Test
    fun testLocalPakCandidateNames() {
        val en = PatchInstaller.localPakCandidateNames(NameStyle.ENGLISH)
        assertTrue(en.contains("WuWaVHEN_99_P.pak"))
        val hv = PatchInstaller.localPakCandidateNames(NameStyle.HAN_VIET)
        assertTrue(hv.contains("WuWaVHHanViet_99_P.pak"))
    }

    @Test
    fun testUninstallPatchReportsFailureWhenCleanupFails() = runBlocking {
        GameDetector.activePackage = "com.kurogame.wutheringwaves.global"
        GameDetector.activeVersion = "3.8.0"
        val commands = mutableListOf<String>()

        val ok = PatchInstaller.uninstallPatch(
            context = null,
            commandRunner = { cmd ->
                commands.add(cmd)
                if (cmd.startsWith("rm -rf")) {
                    ShellResult(1, "", "Permission denied")
                } else {
                    ShellResult(0, "", "")
                }
            }
        ) { _, _ -> }

        assertFalse(ok)
        assertTrue(commands.any { it.contains("WahuFont_") && it.contains("Resource/Base") })
        assertTrue(commands.any { it.contains("MountVH.txt") })
        assertTrue(commands.any { it.contains("patch_temp") && it.contains("font_temp") })
    }

    @Test
    fun testGenerateMountEntryUsesExplicitTargetFilename() {
        val temp = File.createTempFile("patch_temp", ".pak")
        try {
            temp.writeText("WuWaPakContent", Charsets.UTF_8)
            val entry = PatchInstaller.generateMountEntry(temp, "Resource/Base", "WuWaVHEN_99_P.pak")
            assertTrue(entry.startsWith("Resource/Base/WuWaVHEN_99_P,${temp.length()},"))
            assertFalse(entry.contains("patch_temp"))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun testWriteRemoteTextFileDoesNotFailOnChmodPermissionDenied() = runBlocking {
        val tmpDir = File.createTempFile("work_dir", "").apply {
            delete()
            mkdirs()
        }
        try {
            val captured = mutableListOf<String>()
            val res = PatchInstaller.writeRemoteTextFile(
                remotePath = "/sdcard/Android/data/pkg/Mount/MountLang_en.txt",
                content = "::Mount::\n::Del::\n",
                workDir = tmpDir,
                tempName = "temp_MountLang_en.txt",
                commandRunner = { cmd ->
                    captured.add(cmd)
                    ShellResult(0, "", "")
                }
            )
            assertTrue(res.isSuccess)
            assertTrue(captured.single().contains("chmod 664"))
            assertTrue(captured.single().contains("|| true"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun testSanitizePakFileName() {
        assertEquals("Jinhsi_Summer_Bikini.pak", PatchInstaller.sanitizePakFileName("Jinhsi Summer Bikini.pak"))
        assertEquals("Skin_Jinhsi_v1.0_test.pak", PatchInstaller.sanitizePakFileName("Skin,Jinhsi;v1.0 (test)!.pak"))
        assertEquals("Mod_Camera_FOV.pak", PatchInstaller.sanitizePakFileName("Mod_Camera_FOV"))
        val emptyResult = PatchInstaller.sanitizePakFileName("   ")
        assertTrue(emptyResult.startsWith("custom_mod_"))
        assertTrue(emptyResult.endsWith(".pak"))
    }

    @Test
    fun testParseMountEntries() {
        val mountContent = """
            ::Mount::
            Resource/Base/Jinhsi_Skin,123456,abc1234567890abcdef1234567890abcdef12,,,
            Resource/Base/Weapon_Sword,654321,fedcba0987654321fedcba0987654321fedcba,,,
            ::Del::
        """.trimIndent()

        val items = PatchInstaller.parseMountEntries(mountContent, isSkin = true)
        assertEquals(2, items.size)
        assertEquals("Jinhsi_Skin.pak", items[0].fileName)
        assertEquals("Jinhsi_Skin", items[0].pakBaseName)
        assertEquals(123456L, items[0].sizeBytes)
        assertEquals(true, items[0].isSkin)

        assertEquals("Weapon_Sword.pak", items[1].fileName)
        assertEquals(654321L, items[1].sizeBytes)
    }

    @Test
    fun testDetectModConflicts() {
        val mod1 = InstalledModItem("Jinhsi_Summer.pak", "Jinhsi_Summer", 1000, "hash1", true)
        val mod2 = InstalledModItem("Jinhsi_Kimono.pak", "Jinhsi_Kimono", 2000, "hash2", true)
        val mod3 = InstalledModItem("Changli_RedDress.pak", "Changli_RedDress", 3000, "hash3", true)

        val conflicts = PatchInstaller.detectModConflicts(listOf(mod1, mod2, mod3))
        assertEquals(1, conflicts.size)
        assertEquals("Jinhsi", conflicts[0].targetName)
        assertEquals(2, conflicts[0].conflictingMods.size)
        assertTrue(conflicts[0].conflictingMods.contains("Jinhsi_Summer.pak"))
        assertTrue(conflicts[0].conflictingMods.contains("Jinhsi_Kimono.pak"))

        val noConflicts = PatchInstaller.detectModConflicts(listOf(mod1, mod3))
        assertEquals(0, noConflicts.size)
    }
}
