package com.wuwa.viethoa.installer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
