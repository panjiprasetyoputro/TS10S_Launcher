package com.panji.headunitlauncher.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUpdateRepositoryTest {

    @Test
    fun `isNewerVersion compares semantic numeric versions accurately`() {
        assertTrue(AppUpdateRepository.isNewerVersion("v1.4.2", "1.4.1"))
        assertTrue(AppUpdateRepository.isNewerVersion("v1.4.10", "1.4.2"))
        assertTrue(AppUpdateRepository.isNewerVersion("V1.5.0", "1.4.9"))
        assertTrue(AppUpdateRepository.isNewerVersion("2.0", "1.9.9"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.4.1", "1.4.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.4.0", "1.4.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("1.4.1-hotfix", "1.4.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("invalid", "1.4.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("", "1.4.1"))
    }

    @Test
    fun `extractSha256 parses GitHub digest and release notes checksums`() {
        val hex = "81412747142fa51285e8be6bcc42144ed90992c1c3a4e2ecff2eb78be478859a"
        assertEquals(hex, AppUpdateRepository.extractSha256("sha256:$hex"))
        assertEquals(hex, AppUpdateRepository.extractSha256("SHA256:${hex.uppercase()}"))
        assertNull(AppUpdateRepository.extractSha256("md5:abcdef"))
        assertNull(AppUpdateRepository.extractSha256("sha256:short"))
        assertNull(AppUpdateRepository.extractSha256(null))

        val notes = "Topway Mini Launcher v1.4.2\nSHA-256: $hex\n"
        assertEquals(hex, AppUpdateRepository.extractSha256FromNotes(notes))
        assertNull(AppUpdateRepository.extractSha256FromNotes("No checksum here"))
    }

    @Test
    fun `isAllowedDownloadUrl allows only HTTPS GitHub hosts without userinfo`() {
        assertTrue(
            AppUpdateRepository.isAllowedDownloadUrl(
                "https://github.com/panjiprasetyoputro/TS10S_Launcher/releases/download/v1.4.2/Topway_Mini_Launcher-v1.4.2.apk",
            ),
        )
        assertTrue(
            AppUpdateRepository.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/12345",
            ),
        )
        assertTrue(
            AppUpdateRepository.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345",
            ),
        )
        assertFalse(AppUpdateRepository.isAllowedDownloadUrl("http://github.com/a/b.apk"))
        assertFalse(AppUpdateRepository.isAllowedDownloadUrl("https://evil.example.com/a.apk"))
        assertFalse(AppUpdateRepository.isAllowedDownloadUrl("https://user:pass@github.com/a.apk"))
        assertFalse(AppUpdateRepository.isAllowedDownloadUrl("not-a-url"))
    }

    @Test
    fun `sanitizeApkFileName strips path traversal and enforces apk extension`() {
        assertEquals(
            "Topway_Mini_Launcher-v1.4.2.apk",
            AppUpdateRepository.sanitizeApkFileName("Topway_Mini_Launcher-v1.4.2.apk"),
        )
        assertEquals(
            "evil.apk",
            AppUpdateRepository.sanitizeApkFileName("../../dir/evil.apk"),
        )
        assertEquals(
            "build_1.apk",
            AppUpdateRepository.sanitizeApkFileName("build 1"),
        )
        assertEquals(
            "topway_mini_launcher_update.apk",
            AppUpdateRepository.sanitizeApkFileName("///"),
        )
    }

    @Test
    fun `UpdateUiState hasUpdateAvailable reflects actionable update states`() {
        val sample = UpdateReleaseInfo(
            versionName = "1.4.2",
            tagName = "v1.4.2",
            releaseNotes = "Bug fixes",
            apkUrl = "https://github.com/panjiprasetyoputro/TS10S_Launcher/releases/download/v1.4.2/app.apk",
            apkName = "app.apk",
            sizeBytes = 3_500_000L,
            expectedSha256 = null,
            htmlUrl = "https://github.com/panjiprasetyoputro/TS10S_Launcher/releases/tag/v1.4.2",
        )
        assertFalse(UpdateUiState(status = UpdateStatus.Idle).hasUpdateAvailable)
        assertFalse(UpdateUiState(status = UpdateStatus.Checking).hasUpdateAvailable)
        assertFalse(UpdateUiState(status = UpdateStatus.UpToDate).hasUpdateAvailable)
        assertFalse(UpdateUiState(status = UpdateStatus.Error("err")).hasUpdateAvailable)
        assertTrue(UpdateUiState(status = UpdateStatus.Available(sample)).hasUpdateAvailable)
        assertTrue(UpdateUiState(status = UpdateStatus.Downloading(sample, 50, 100, 200)).hasUpdateAvailable)
        assertTrue(UpdateUiState(status = UpdateStatus.ReadyToInstall(sample, File("app.apk"))).hasUpdateAvailable)
    }
}
