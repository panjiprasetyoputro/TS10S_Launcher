package com.panji.headunitlauncher.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.panji.headunitlauncher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class UpdateReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkName: String,
    val sizeBytes: Long,
    val expectedSha256: String?,
    val htmlUrl: String,
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val release: UpdateReleaseInfo) : UpdateStatus
    data class Downloading(
        val release: UpdateReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateStatus
    data class ReadyToInstall(
        val release: UpdateReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean = false,
    ) : UpdateStatus
    data class Error(
        val message: String,
        val release: UpdateReleaseInfo? = null,
    ) : UpdateStatus
}

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val status: UpdateStatus = UpdateStatus.Idle,
    val lastCheckedMillis: Long = 0L,
) {
    val hasUpdateAvailable: Boolean
        get() = status is UpdateStatus.Available ||
            status is UpdateStatus.Downloading ||
            status is UpdateStatus.ReadyToInstall
}

class AppUpdateRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val checkMutex = Mutex()
    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME).apply { if (!exists()) mkdirs() }

    private val _state = MutableStateFlow(
        UpdateUiState(
            currentVersion = BuildConfig.VERSION_NAME,
            status = UpdateStatus.Idle,
            lastCheckedMillis = prefs.getLong(KEY_LAST_CHECKED_MS, 0L),
        ),
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun cleanupOldApks() {
        val dir = File(context.cacheDir, UPDATES_DIR_NAME)
        if (!dir.exists()) return
        val currentVersion = BuildConfig.VERSION_NAME
        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            if (file.name.endsWith(".tmp")) {
                file.delete()
                return@forEach
            }
            if (file.name.endsWith(".apk")) {
                val activeRelease = currentActiveRelease()
                val matchesPending = activeRelease != null &&
                    file.name == activeRelease.apkName &&
                    isNewerVersion(activeRelease.tagName, currentVersion)
                if (!matchesPending) {
                    file.delete()
                }
            }
        }
    }

    suspend fun checkForUpdates(manual: Boolean): UpdateStatus {
        if (!manual) {
            val lastChecked = prefs.getLong(KEY_LAST_CHECKED_MS, 0L)
            if (System.currentTimeMillis() - lastChecked < AUTO_CHECK_INTERVAL_MS) {
                return _state.value.status
            }
            if (_state.value.hasUpdateAvailable) {
                return _state.value.status
            }
        }
        if (!checkMutex.tryLock()) return _state.value.status
        try {
            val previousRelease = currentActiveRelease()
            if (_state.value.status is UpdateStatus.Downloading) {
                return _state.value.status
            }
            _state.value = _state.value.copy(status = UpdateStatus.Checking)

            val result = withContext(Dispatchers.IO) { fetchLatestRelease(BuildConfig.VERSION_NAME) }
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_CHECKED_MS, now).apply()

            val nextStatus = result.fold(
                onSuccess = { release ->
                    if (release == null) {
                        UpdateStatus.UpToDate
                    } else {
                        val cachedApk = File(updatesDir, release.apkName)
                        if (cachedApk.exists() && cachedApk.length() > 0L && matchesExpectedSizeOrHash(cachedApk, release)) {
                            UpdateStatus.ReadyToInstall(
                                release = release,
                                apkFile = cachedApk,
                                needsInstallPermission = !context.packageManager.canRequestPackageInstalls(),
                            )
                        } else {
                            UpdateStatus.Available(release)
                        }
                    }
                },
                onFailure = { error ->
                    UpdateStatus.Error(
                        message = error.message ?: "Gagal memeriksa pembaruan.",
                        release = previousRelease,
                    )
                },
            )
            _state.value = _state.value.copy(
                status = nextStatus,
                lastCheckedMillis = now,
            )
            return nextStatus
        } finally {
            checkMutex.unlock()
        }
    }

    suspend fun downloadUpdate(release: UpdateReleaseInfo): UpdateStatus {
        if (!checkMutex.tryLock()) return _state.value.status
        try {
            if (!isAllowedDownloadUrl(release.apkUrl)) {
                val err = UpdateStatus.Error("URL unduhan tidak valid.", release)
                _state.value = _state.value.copy(status = err)
                return err
            }

            _state.value = _state.value.copy(
                status = UpdateStatus.Downloading(
                    release = release,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = release.sizeBytes,
                ),
            )

            val safeName = sanitizeApkFileName(release.apkName)
            val targetFile = File(updatesDir, safeName)
            val tempFile = File(updatesDir, "$safeName.tmp")

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = openGitHubConnection(release.apkUrl, acceptJson = false)
                    try {
                        val code = conn.responseCode
                        if (code != HttpURLConnection.HTTP_OK) {
                            throw IllegalStateException("Gagal mengunduh APK (HTTP $code).")
                        }
                        val finalUrl = conn.url?.toString()
                        if (finalUrl != null && !isAllowedDownloadUrl(finalUrl)) {
                            throw IllegalStateException("Redirect unduhan tidak diizinkan.")
                        }
                        val total = conn.contentLengthLong.takeIf { it > 0L } ?: release.sizeBytes
                        val digest = MessageDigest.getInstance("SHA-256")
                        var downloaded = 0L
                        var lastReportedPercent = -1

                        conn.inputStream.use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                    digest.update(buffer, 0, read)
                                    downloaded += read
                                    val pct = if (total > 0L) {
                                        ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                    } else {
                                        0
                                    }
                                    if (pct != lastReportedPercent) {
                                        lastReportedPercent = pct
                                        _state.value = _state.value.copy(
                                            status = UpdateStatus.Downloading(
                                                release = release,
                                                progressPercent = pct,
                                                downloadedBytes = downloaded,
                                                totalBytes = total,
                                            ),
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (downloaded <= 0L) {
                            throw IllegalStateException("File APK kosong.")
                        }
                        val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!release.expectedSha256.isNullOrBlank() &&
                            !actualSha256.equals(release.expectedSha256, ignoreCase = true)
                        ) {
                            throw IllegalStateException("Verifikasi SHA-256 gagal. File mungkin rusak.")
                        }

                        if (targetFile.exists()) targetFile.delete()
                        if (!tempFile.renameTo(targetFile)) {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        }
                        targetFile
                    } finally {
                        conn.disconnect()
                    }
                }.onFailure {
                    if (tempFile.exists()) tempFile.delete()
                }
            }

            val nextStatus = result.fold(
                onSuccess = { file ->
                    UpdateStatus.ReadyToInstall(
                        release = release,
                        apkFile = file,
                        needsInstallPermission = !context.packageManager.canRequestPackageInstalls(),
                    )
                },
                onFailure = { error ->
                    UpdateStatus.Error(
                        message = error.message ?: "Gagal mengunduh pembaruan.",
                        release = release,
                    )
                },
            )
            _state.value = _state.value.copy(status = nextStatus)
            return nextStatus
        } finally {
            checkMutex.unlock()
        }
    }

    /**
     * Launches Android's package installer for a downloaded APK, or redirects the user
     * once to allow installs from this app when permission is not yet granted.
     */
    fun triggerInstall(apkFile: File, release: UpdateReleaseInfo): Boolean {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            _state.value = _state.value.copy(
                status = UpdateStatus.Error("File APK tidak ditemukan. Unduh ulang.", release),
            )
            return false
        }

        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = _state.value.copy(
                status = UpdateStatus.ReadyToInstall(
                    release = release,
                    apkFile = apkFile,
                    needsInstallPermission = true,
                ),
            )
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(permIntent)
                true
            }.getOrDefault(false)
        }

        _state.value = _state.value.copy(
            status = UpdateStatus.ReadyToInstall(
                release = release,
                apkFile = apkFile,
                needsInstallPermission = false,
            ),
        )

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse { error ->
            _state.value = _state.value.copy(
                status = UpdateStatus.Error(
                    message = "Gagal membuka installer: ${error.message ?: "error"}",
                    release = release,
                ),
            )
            false
        }
    }

    fun refreshInstallPermissionState() {
        val current = _state.value.status
        if (current is UpdateStatus.ReadyToInstall) {
            val needs = !context.packageManager.canRequestPackageInstalls()
            if (needs != current.needsInstallPermission) {
                _state.value = _state.value.copy(
                    status = current.copy(needsInstallPermission = needs),
                )
            }
        }
    }

    private fun currentActiveRelease(): UpdateReleaseInfo? = when (val s = _state.value.status) {
        is UpdateStatus.Available -> s.release
        is UpdateStatus.Downloading -> s.release
        is UpdateStatus.ReadyToInstall -> s.release
        is UpdateStatus.Error -> s.release
        else -> null
    }

    private fun matchesExpectedSizeOrHash(file: File, release: UpdateReleaseInfo): Boolean {
        if (release.sizeBytes > 0L && file.length() != release.sizeBytes) return false
        val expected = release.expectedSha256
        if (expected.isNullOrBlank()) return file.length() > 0L
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            actual.equals(expected, ignoreCase = true)
        }.getOrDefault(false)
    }

    private fun fetchLatestRelease(currentVersion: String): Result<UpdateReleaseInfo?> = runCatching {
        val conn = openGitHubConnection(LATEST_RELEASE_URL, acceptJson = true)
        try {
            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_NOT_FOUND -> return@runCatching null
                HttpURLConnection.HTTP_FORBIDDEN, 429 ->
                    throw IllegalStateException("Batas permintaan GitHub tercapai. Coba lagi nanti.")
                else ->
                    throw IllegalStateException("Server update merespons HTTP $code.")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseLatestReleaseJson(body, currentVersion)
        } finally {
            conn.disconnect()
        }
    }

    private fun openGitHubConnection(urlStr: String, acceptJson: Boolean): HttpURLConnection {
        return (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 8_000
            readTimeout = if (acceptJson) 8_000 else 30_000
            setRequestProperty(
                "User-Agent",
                "TopwayMiniLauncher/${BuildConfig.VERSION_NAME} (+https://github.com/panjiprasetyoputro/TS10S_Launcher)",
            )
            if (acceptJson) {
                setRequestProperty("Accept", "application/vnd.github+json")
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "ota_update_prefs"
        private const val KEY_LAST_CHECKED_MS = "last_checked_ms"
        private const val UPDATES_DIR_NAME = "updates"
        private const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/panjiprasetyoputro/TS10S_Launcher/releases/latest"

        private val ALLOWED_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
        )
        private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
        private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._-]")

        internal fun parseLatestReleaseJson(rawJson: String, currentVersion: String): UpdateReleaseInfo? {
            return runCatching {
                val obj = JSONObject(rawJson)
                if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
                    return@runCatching null
                }
                val tagName = obj.optString("tag_name").trim()
                if (tagName.isBlank() || !isNewerVersion(tagName, currentVersion)) {
                    return@runCatching null
                }
                val assets = obj.optJSONArray("assets") ?: return@runCatching null
                var chosenAsset: JSONObject? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        chosenAsset = asset
                        break
                    }
                }
                val asset = chosenAsset ?: return@runCatching null
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (!isAllowedDownloadUrl(downloadUrl)) return@runCatching null

                val apkName = sanitizeApkFileName(asset.optString("name"))
                val notes = obj.optString("body").trim()
                val sha256 = extractSha256(
                    if (asset.isNull("digest")) null else asset.optString("digest", ""),
                ) ?: extractSha256FromNotes(notes)

                UpdateReleaseInfo(
                    versionName = normalizeVersion(tagName),
                    tagName = tagName,
                    releaseNotes = notes,
                    apkUrl = downloadUrl,
                    apkName = apkName,
                    sizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L),
                    expectedSha256 = sha256,
                    htmlUrl = obj.optString("html_url").trim(),
                )
            }.getOrNull()
        }

        internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remoteParts = parseNumericVersionParts(remoteTag) ?: return false
            val currentParts = parseNumericVersionParts(currentVersion) ?: return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V")

        private fun parseNumericVersionParts(raw: String): List<Int>? {
            val core = normalizeVersion(raw).substringBefore("-").substringBefore("+").trim()
            if (core.isBlank()) return null
            val segments = core.split(".")
            val parsed = segments.map { it.toIntOrNull() ?: return null }
            return parsed.takeIf { it.isNotEmpty() }
        }

        internal fun extractSha256(digestField: String?): String? {
            if (digestField.isNullOrBlank()) return null
            val raw = digestField.trim().removePrefix("sha256:").removePrefix("SHA256:").trim()
            return raw.takeIf { SHA256_REGEX.matches(it) }?.lowercase(Locale.US)
        }

        internal fun extractSha256FromNotes(notes: String): String? {
            if (notes.isBlank()) return null
            val match = Regex("(?i)sha-?256[^0-9a-f]{0,16}([0-9a-f]{64})").find(notes)
            return match?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
        }

        internal fun isAllowedDownloadUrl(url: String): Boolean {
            val parsed = runCatching { URI(url.trim()) }.getOrNull() ?: return false
            if (!parsed.scheme.equals("https", ignoreCase = true)) return false
            if (!parsed.userInfo.isNullOrEmpty()) return false
            val host = parsed.host?.lowercase(Locale.US) ?: return false
            return host in ALLOWED_HOSTS
        }

        internal fun sanitizeApkFileName(rawName: String): String {
            val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            val cleaned = UNSAFE_FILE_CHARS.replace(base, "_").trim('.')
            return when {
                cleaned.isBlank() -> "topway_mini_launcher_update.apk"
                cleaned.endsWith(".apk", ignoreCase = true) -> cleaned
                else -> "$cleaned.apk"
            }
        }
    }
}
