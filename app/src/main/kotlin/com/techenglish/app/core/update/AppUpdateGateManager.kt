package com.techenglish.app.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import com.techenglish.app.BuildConfig
import com.techenglish.app.core.datastore.StoredUserPreferences
import com.techenglish.app.core.datastore.UserPreferencesDataStore
import com.techenglish.app.core.network.AppVersionMetadataDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

fun interface ApkSignatureVerifier {
    fun verifyApkMatchesInstalledPackage(context: Context, apkFile: File): Boolean
}

object PackageManagerApkSignatureVerifier : ApkSignatureVerifier {
    override fun verifyApkMatchesInstalledPackage(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.isFile) return false
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val installedInfo = runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull() ?: return false
        val archiveInfo = runCatching { pm.getPackageArchiveInfo(apkFile.absolutePath, flags) }.getOrNull() ?: return false
        if (archiveInfo.packageName != context.packageName) return false

        val installedDigests = extractCertSha256Digests(installedInfo)
        val archiveDigests = extractCertSha256Digests(archiveInfo)
        if (installedDigests.isEmpty() || archiveDigests.isEmpty()) return false
        return installedDigests.intersect(archiveDigests).isNotEmpty()
    }

    private fun extractCertSha256Digests(pkgInfo: PackageInfo): Set<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                emptyArray()
            }
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures ?: emptyArray()
        }
        if (signatures.isEmpty()) return emptySet()
        val digest = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            digest.reset()
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}

sealed interface UpdateGateState {
    data object UpToDate : UpdateGateState

    data class Optional(
        val latestVersionCode: Int,
        val latestVersionName: String,
        val apkUrl: String,
        val apkSha256: String,
        val changelogRu: String
    ) : UpdateGateState

    data class Required(
        val minSupportedVersionCode: Int,
        val latestVersionCode: Int,
        val latestVersionName: String,
        val apkUrl: String,
        val apkSha256: String,
        val changelogRu: String
    ) : UpdateGateState
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState

    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressFraction: Float
    ) : ApkDownloadState

    data class ReadyToInstall(
        val apkFile: File,
        val sha256Hex: String
    ) : ApkDownloadState

    data class NeedsInstallPermission(
        val apkFile: File
    ) : ApkDownloadState

    data class Error(
        val messageRu: String
    ) : ApkDownloadState
}

@Singleton
class AppUpdateGateManager internal constructor(
    private val context: Context,
    private val apiClient: TechEnglishApiClient,
    private val userPrefs: UserPreferencesDataStore,
    private val appScope: CoroutineScope,
    private val currentVersionCode: Int,
    private val currentVersionName: String,
    private val fallbackManifestUrl: String,
    private val clockMs: () -> Long,
    allowedHosts: Set<String>,
    private val apkSignatureVerifier: ApkSignatureVerifier,
    private val flavorUpdateInstaller: FlavorUpdateInstaller = PlatformUpdateInstallerFactory.create(),
    private val pinnedApiBaseUrl: String = BuildConfig.API_BASE_URL
) {
    private val normalizedAllowedHosts: Set<String> = allowedHosts
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()

    internal constructor(
        context: Context,
        apiClient: TechEnglishApiClient,
        userPrefs: UserPreferencesDataStore,
        appScope: CoroutineScope,
        currentVersionCode: Int,
        currentVersionName: String,
        fallbackManifestUrl: String,
        clockMs: () -> Long
    ) : this(
        context = context,
        apiClient = apiClient,
        userPrefs = userPrefs,
        appScope = appScope,
        currentVersionCode = currentVersionCode,
        currentVersionName = currentVersionName,
        fallbackManifestUrl = fallbackManifestUrl,
        clockMs = clockMs,
        allowedHosts = DEFAULT_ALLOWED_APK_HOSTS,
        apkSignatureVerifier = PackageManagerApkSignatureVerifier,
        flavorUpdateInstaller = PlatformUpdateInstallerFactory.create(),
        pinnedApiBaseUrl = BuildConfig.API_BASE_URL
    )

    @Inject
    constructor(
        @ApplicationContext context: Context,
        apiClient: TechEnglishApiClient,
        userPrefs: UserPreferencesDataStore,
        @ApplicationScope appScope: CoroutineScope,
        flavorUpdateInstaller: FlavorUpdateInstaller
    ) : this(
        context = context,
        apiClient = apiClient,
        userPrefs = userPrefs,
        appScope = appScope,
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME,
        fallbackManifestUrl = BuildConfig.OTA_MANIFEST_FALLBACK_URL,
        clockMs = { System.currentTimeMillis() },
        allowedHosts = DEFAULT_ALLOWED_APK_HOSTS,
        apkSignatureVerifier = PackageManagerApkSignatureVerifier,
        flavorUpdateInstaller = flavorUpdateInstaller,
        pinnedApiBaseUrl = BuildConfig.API_BASE_URL
    )

    private val checkMutex = Mutex()
    private var activeDownloadJob: Job? = null

    @Volatile
    private var lastCheckTimestampMs: Long = 0L

    private val _gateState = MutableStateFlow<UpdateGateState>(UpdateGateState.UpToDate)
    val gateState: StateFlow<UpdateGateState> = _gateState.asStateFlow()

    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

    init {
        appScope.launch {
            val prefs = runCatching { userPrefs.preferencesFlow.first() }.getOrNull()
            if (prefs != null) {
                _gateState.value = evaluateGateState(
                    currentVersionCode = currentVersionCode,
                    remoteMeta = null,
                    cachedPrefs = prefs,
                    nowMs = clockMs()
                )
            }
        }
    }

    fun checkForUpdatesAsync(force: Boolean = false) {
        appScope.launch {
            checkForUpdates(force = force)
        }
    }

    suspend fun checkForUpdates(force: Boolean = false): UpdateGateState = checkMutex.withLock {
        val now = clockMs()
        val cachedPrefs = runCatching { userPrefs.preferencesFlow.first() }.getOrDefault(StoredUserPreferences())

        // Always evaluate cached floor first so offline Required gate applies immediately
        val cachedState = evaluateGateState(
            currentVersionCode = currentVersionCode,
            remoteMeta = null,
            cachedPrefs = cachedPrefs,
            nowMs = now
        )
        if (_gateState.value == UpdateGateState.UpToDate && cachedState is UpdateGateState.Required) {
            _gateState.value = cachedState
        }

        if (!force && lastCheckTimestampMs > 0L && (now - lastCheckTimestampMs) < THROTTLE_INTERVAL_MS) {
            return _gateState.value
        }
        lastCheckTimestampMs = now

        val remoteMeta = fetchRemoteMetadataWithFallback()
        if (remoteMeta != null && remoteMeta.latestVersionCode > 0) {
            val remoteEffectiveMin = if (remoteMeta.forceUpdate) {
                maxOf(remoteMeta.minSupportedVersionCode, remoteMeta.latestVersionCode)
            } else {
                remoteMeta.minSupportedVersionCode
            }
            val effectiveMin = maxOf(remoteEffectiveMin, cachedPrefs.cachedMinSupportedVersionCode)
            val resolvedApkUrl = remoteMeta.apkUrl.ifBlank { cachedPrefs.cachedLatestApkUrl }.ifBlank { DEFAULT_RELEASES_URL }
            val resolvedVersionName = remoteMeta.latestVersionName.ifBlank { cachedPrefs.cachedLatestVersionName }
            val resolvedSha256 = remoteMeta.apkSha256.trim().lowercase()
            val resolvedChangelog = remoteMeta.changelogRu.ifBlank { cachedPrefs.cachedChangelogRu }

            userPrefs.saveCachedUpdateMetadata(
                minSupportedVersionCode = effectiveMin,
                latestVersionCode = maxOf(remoteMeta.latestVersionCode, cachedPrefs.cachedLatestVersionCode),
                latestVersionName = resolvedVersionName,
                latestApkUrl = resolvedApkUrl,
                apkSha256 = resolvedSha256,
                changelogRu = resolvedChangelog
            )

            val updatedPrefs = cachedPrefs.copy(
                cachedMinSupportedVersionCode = effectiveMin,
                cachedLatestVersionCode = maxOf(remoteMeta.latestVersionCode, cachedPrefs.cachedLatestVersionCode),
                cachedLatestVersionName = resolvedVersionName,
                cachedLatestApkUrl = resolvedApkUrl,
                cachedApkSha256 = resolvedSha256,
                cachedChangelogRu = resolvedChangelog
            )
            val nextState = evaluateGateState(
                currentVersionCode = currentVersionCode,
                remoteMeta = remoteMeta,
                cachedPrefs = updatedPrefs,
                nowMs = now
            )
            _gateState.value = nextState
            return nextState
        }

        _gateState.value = cachedState
        return cachedState
    }

    private suspend fun fetchRemoteMetadataWithFallback(): AppVersionMetadataDto? {
        try {
            val primary = apiClient.fetchAppVersionFromUrl(pinnedApiBaseUrl)
            if (primary.latestVersionCode > 0 || primary.minSupportedVersionCode > 0) {
                return primary
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Render cold start, timeout, or offline -> fall back to static OTA manifest
        }

        if (fallbackManifestUrl.isBlank() || !fallbackManifestUrl.trim().startsWith("https://", ignoreCase = true)) {
            return null
        }
        return try {
            val fallback = apiClient.fetchAppVersionFromFallback(fallbackManifestUrl)
            fallback.takeIf { it.latestVersionCode > 0 || it.minSupportedVersionCode > 0 }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    suspend fun snoozeOptionalFor24Hours() {
        val until = clockMs() + OPTIONAL_SNOOZE_DURATION_MS
        userPrefs.setOptionalUpdateSnoozedUntil(until)
        if (_gateState.value is UpdateGateState.Optional) {
            _gateState.value = UpdateGateState.UpToDate
        }
    }

    fun startDownloadAndInstall(
        activityContext: Context,
        apkUrl: String,
        expectedSha256: String
    ) {
        if (!flavorUpdateInstaller.supportsInAppApkInstall) {
            flavorUpdateInstaller.installUpdate(activityContext, File(context.cacheDir, APK_FILE_NAME))
            return
        }
        if (activeDownloadJob?.isActive == true) return
        val currentDl = _downloadState.value
        if (currentDl is ApkDownloadState.ReadyToInstall && currentDl.apkFile.exists()) {
            triggerInstallApk(activityContext, currentDl.apkFile)
            return
        }
        if (currentDl is ApkDownloadState.NeedsInstallPermission && currentDl.apkFile.exists()) {
            triggerInstallApk(activityContext, currentDl.apkFile)
            return
        }

        activeDownloadJob = appScope.launch {
            val result = downloadAndVerifyApk(apkUrl = apkUrl, expectedSha256 = expectedSha256)
            result.onSuccess { apkFile ->
                withContext(Dispatchers.Main) {
                    triggerInstallApk(activityContext, apkFile)
                }
            }
        }
    }

    suspend fun downloadAndVerifyApk(
        apkUrl: String,
        expectedSha256: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val expectedClean = expectedSha256.trim().lowercase()
        if (!SHA256_HEX_REGEX.matches(expectedClean)) {
            val msg = "Отсутствует или некорректен SHA-256 хеш обновления. Установка заблокирована."
            _downloadState.value = ApkDownloadState.Error(msg)
            return@withContext Result.failure(SecurityException(msg))
        }

        val cleanUrl = apkUrl.trim()
        val parsedUri = runCatching { URI(cleanUrl) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase().orEmpty()
        val host = parsedUri?.host?.lowercase().orEmpty()
        if (cleanUrl.isBlank() || scheme != "https" || host.isBlank()) {
            val msg = "Некорректная или незащищённая ссылка на APK-обновление (требуется HTTPS)."
            _downloadState.value = ApkDownloadState.Error(msg)
            return@withContext Result.failure(SecurityException(msg))
        }
        if (host !in normalizedAllowedHosts) {
            val msg = "Недоверенный хост загрузки обновления ($host). Установка заблокирована."
            _downloadState.value = ApkDownloadState.Error(msg)
            return@withContext Result.failure(SecurityException("Untrusted APK host: $host"))
        }

        val updatesDir = File(context.cacheDir, APK_CACHE_SUBDIR).apply { mkdirs() }
        val partFile = File(updatesDir, "$APK_FILE_NAME.part")
        val finalFile = File(updatesDir, APK_FILE_NAME)
        partFile.delete()

        try {
            _downloadState.value = ApkDownloadState.Downloading(0L, -1L, 0f)
            apiClient.downloadApkToFile(cleanUrl, partFile) { downloaded, total ->
                val fraction = if (total > 0L) {
                    (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                _downloadState.value = ApkDownloadState.Downloading(
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progressFraction = fraction
                )
            }

            if (!partFile.exists() || partFile.length() == 0L) {
                partFile.delete()
                val msg = "Загруженный файл обновления пуст или повреждён."
                _downloadState.value = ApkDownloadState.Error(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val actualSha = computeFileSha256(partFile)
            if (!actualSha.equals(expectedClean, ignoreCase = true)) {
                partFile.delete()
                finalFile.delete()
                val msg = "Ошибка проверки целостности APK (SHA-256 не совпадает). Установка заблокирована."
                _downloadState.value = ApkDownloadState.Error(msg)
                return@withContext Result.failure(SecurityException("SHA-256 mismatch: expected=$expectedClean actual=$actualSha"))
            }

            if (!apkSignatureVerifier.verifyApkMatchesInstalledPackage(context, partFile)) {
                partFile.delete()
                finalFile.delete()
                val msg = "Подпись загруженного APK не совпадает с подписью установленного приложения. Установка заблокирована."
                _downloadState.value = ApkDownloadState.Error(msg)
                return@withContext Result.failure(SecurityException("APK signing certificate mismatch"))
            }

            if (finalFile.exists()) finalFile.delete()
            val moved = partFile.renameTo(finalFile)
            val targetApk = if (moved) finalFile else partFile.copyTo(finalFile, overwrite = true).also { partFile.delete() }

            _downloadState.value = ApkDownloadState.ReadyToInstall(targetApk, actualSha)
            Result.success(targetApk)
        } catch (ce: CancellationException) {
            partFile.delete()
            _downloadState.value = ApkDownloadState.Idle
            throw ce
        } catch (err: Exception) {
            partFile.delete()
            val msg = "Не удалось скачать обновление: ${err.localizedMessage ?: "проверьте соединение с сетью"}"
            _downloadState.value = ApkDownloadState.Error(msg)
            Result.failure(err)
        }
    }

    fun triggerInstallApk(activityContext: Context, apkFile: File): Boolean {
        if (!flavorUpdateInstaller.supportsInAppApkInstall) {
            return flavorUpdateInstaller.installUpdate(activityContext, apkFile).isSuccess
        }
        if (!apkFile.exists()) {
            _downloadState.value = ApkDownloadState.Error("Файл обновления не найден. Скачайте APK повторно.")
            return false
        }
        if (!apkSignatureVerifier.verifyApkMatchesInstalledPackage(context, apkFile)) {
            apkFile.delete()
            val msg = "Подпись файла обновления не прошла проверку. Установка заблокирована."
            _downloadState.value = ApkDownloadState.Error(msg)
            return false
        }

        if (!flavorUpdateInstaller.canRequestPackageInstalls(context)) {
            _downloadState.value = ApkDownloadState.NeedsInstallPermission(apkFile)
            flavorUpdateInstaller.openInstallSettings(activityContext)
            return false
        }

        return flavorUpdateInstaller.installUpdate(activityContext, apkFile).fold(
            onSuccess = { true },
            onFailure = { err ->
                _downloadState.value = ApkDownloadState.Error(
                    "Не удалось запустить установщик Android: ${err.localizedMessage ?: "откройте загрузку в браузере"}"
                )
                false
            }
        )
    }

    fun openInstallUnknownAppsSettings(activityContext: Context) {
        flavorUpdateInstaller.openInstallSettings(activityContext)
    }

    fun onHostResumed(activityContext: Context) {
        val dl = _downloadState.value
        if (dl is ApkDownloadState.NeedsInstallPermission && dl.apkFile.exists()) {
            if (flavorUpdateInstaller.supportsInAppApkInstall &&
                flavorUpdateInstaller.canRequestPackageInstalls(context)
            ) {
                _downloadState.value = ApkDownloadState.ReadyToInstall(dl.apkFile, "")
                triggerInstallApk(activityContext, dl.apkFile)
            }
        }
        checkForUpdatesAsync(force = false)
    }

    fun openDownloadPageInBrowser(activityContext: Context, apkUrl: String) {
        val clean = apkUrl.trim()
        val parsed = runCatching { URI(clean) }.getOrNull()
        val target = if (
            parsed?.scheme?.equals("https", ignoreCase = true) == true &&
            parsed.host?.lowercase() in normalizedAllowedHosts
        ) {
            clean
        } else {
            DEFAULT_RELEASES_URL
        }
        runCatching {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(browserIntent)
        }
    }

    companion object {
        const val THROTTLE_INTERVAL_MS = 5L * 60L * 1000L
        const val OPTIONAL_SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L
        const val APK_CACHE_SUBDIR = "apk_updates"
        const val APK_FILE_NAME = "techenglish-update.apk"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        const val DEFAULT_RELEASES_URL = "https://github.com/tuychievmt/techenglish/releases/latest"
        private val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
        val DEFAULT_ALLOWED_APK_HOSTS: Set<String> = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "raw.githubusercontent.com"
        )

        fun evaluateGateState(
            currentVersionCode: Int,
            remoteMeta: AppVersionMetadataDto?,
            cachedPrefs: StoredUserPreferences,
            nowMs: Long
        ): UpdateGateState {
            val remoteEffectiveMin = if (remoteMeta != null) {
                if (remoteMeta.forceUpdate) {
                    maxOf(remoteMeta.minSupportedVersionCode, remoteMeta.latestVersionCode)
                } else {
                    remoteMeta.minSupportedVersionCode
                }
            } else {
                0
            }

            val effectiveMinSupported = maxOf(remoteEffectiveMin, cachedPrefs.cachedMinSupportedVersionCode)
            val resolvedLatestCode = maxOf(
                remoteMeta?.latestVersionCode ?: 0,
                cachedPrefs.cachedLatestVersionCode,
                effectiveMinSupported
            )
            val resolvedVersionName = remoteMeta?.latestVersionName?.takeIf { it.isNotBlank() }
                ?: cachedPrefs.cachedLatestVersionName.ifBlank { "новой версии" }
            val resolvedApkUrl = remoteMeta?.apkUrl?.takeIf { it.isNotBlank() }
                ?: cachedPrefs.cachedLatestApkUrl.ifBlank { DEFAULT_RELEASES_URL }
            val resolvedSha256 = remoteMeta?.apkSha256?.trim()?.lowercase()
                ?: cachedPrefs.cachedApkSha256.trim().lowercase()
            val resolvedChangelog = remoteMeta?.changelogRu?.takeIf { it.isNotBlank() }
                ?: cachedPrefs.cachedChangelogRu.ifBlank {
                    "• Критические улучшения стабильности, безопасности и синхронизации"
                }

            if (currentVersionCode < effectiveMinSupported) {
                return UpdateGateState.Required(
                    minSupportedVersionCode = effectiveMinSupported,
                    latestVersionCode = resolvedLatestCode,
                    latestVersionName = resolvedVersionName,
                    apkUrl = resolvedApkUrl,
                    apkSha256 = resolvedSha256,
                    changelogRu = resolvedChangelog
                )
            }

            if (remoteMeta != null && currentVersionCode < remoteMeta.latestVersionCode) {
                val isSnoozed = nowMs < cachedPrefs.optionalUpdateSnoozedUntilMs
                if (!isSnoozed) {
                    return UpdateGateState.Optional(
                        latestVersionCode = remoteMeta.latestVersionCode,
                        latestVersionName = resolvedVersionName,
                        apkUrl = resolvedApkUrl,
                        apkSha256 = resolvedSha256,
                        changelogRu = resolvedChangelog
                    )
                }
            }

            return UpdateGateState.UpToDate
        }

        fun computeFileSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val read = fis.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
