package com.rywent.pixelhabit.updates

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection

internal data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion): Int =
        compareValuesBy(this, other, ReleaseVersion::major, ReleaseVersion::minor, ReleaseVersion::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val stableTag = Regex("v?([0-9]+)\\.([0-9]+)\\.([0-9]+)")

        fun parse(text: String): ReleaseVersion? {
            val (major, minor, patch) = stableTag.matchEntire(text)?.destructured ?: return null
            return ReleaseVersion(
                major.toIntOrNull() ?: return null,
                minor.toIntOrNull() ?: return null,
                patch.toIntOrNull() ?: return null
            )
        }
    }
}

@Serializable
internal data class ReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long,
    val digest: String? = null,
    val state: String = "uploaded"
)

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tag: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<ReleaseAsset> = emptyList()
)

internal data class AppRelease(val version: ReleaseVersion, val asset: ReleaseAsset)
internal data class DownloadedUpdate(val release: AppRelease, val file: File, val versionCode: Long)

internal class UpdateException(message: String) : IOException(message)

internal fun GitHubRelease.newerApk(current: ReleaseVersion): AppRelease? {
    val version = ReleaseVersion.parse(tag) ?: return null
    if (draft || prerelease || version <= current) return null
    val apkName = "PixelHabit-v$version.apk"
    val asset = assets.firstOrNull {
        it.name.equals(apkName, ignoreCase = true) && it.state == "uploaded" && it.size > 0 &&
            it.url.equals("https://github.com/Rywent/PixelHabit/releases/download/$tag/${it.name}", ignoreCase = true)
    } ?: throw UpdateException("PixelHabit v$version is published without an update APK.")
    return AppRelease(version, asset)
}

internal class GitHubUpdates @Inject constructor(@ApplicationContext private val context: Context) {
    private val packages = context.packageManager
    private val prefs = context.getSharedPreferences("github_updates", Context.MODE_PRIVATE)
    private val cache = File(context.cacheDir, "updates")
    private val json = Json { ignoreUnknownKeys = true }

    val canInstall: Boolean get() = packages.canRequestPackageInstalls()

    fun shouldCheck(now: Long): Boolean {
        val lastCheck = prefs.getLong("last_check", 0L)
        return now < lastCheck || now - lastCheck >= 24 * 60 * 60 * 1000L
    }

    suspend fun check(): AppRelease? = withContext(Dispatchers.IO) {
        prefs.edit().putLong("last_check", System.currentTimeMillis()).apply()
        val current = installedPackage().versionName?.let(ReleaseVersion::parse)
            ?: throw UpdateException("Couldn’t read this app’s version.")
        val endpoint = URL("https://api.github.com/repos/Rywent/PixelHabit/releases/latest")
        val connection = connect(endpoint, api = true)
        try {
            when (connection.responseCode) {
                404 -> null
                200 -> connection.inputStream.bufferedReader().use {
                    json.decodeFromString<GitHubRelease>(it.readText()).newerApk(current)
                }
                else -> throw UpdateException("GitHub couldn’t check for updates. Try again later.")
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(release: AppRelease, onProgress: (Long) -> Unit): DownloadedUpdate =
        withContext(Dispatchers.IO) {
            if (!cache.isDirectory && !cache.mkdirs()) throw IOException("Update cache unavailable")
            val partial = File(cache, "update-partial.apk")
            val apk = File(cache, "update.apk")
            apk.delete()
            val connection = connect(URL(release.asset.url), api = false)
            try {
                if (connection.responseCode != 200) throw UpdateException("Couldn’t download the release APK.")
                val digest = MessageDigest.getInstance("SHA-256")
                var bytes = 0L
                connection.inputStream.use { input ->
                    partial.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            bytes += read
                            if (bytes > release.asset.size) throw UpdateException("The update download is incomplete.")
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            onProgress(bytes)
                        }
                    }
                }
                if (bytes != release.asset.size) throw UpdateException("The update download is incomplete.")
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                val expected = release.asset.digest
                if (expected != null && !expected.equals("sha256:$hash", ignoreCase = true)) {
                    throw UpdateException("The downloaded APK doesn’t match the GitHub release.")
                }

                val versionCode = validateApk(partial, release.version)
                ensureActive()
                if (!partial.renameTo(apk)) throw IOException("Could not save update APK")
                DownloadedUpdate(release, apk, versionCode)
            } finally {
                connection.disconnect()
                partial.delete()
            }
        }

    suspend fun install(update: DownloadedUpdate): Int = withContext(Dispatchers.IO) {
        if (!canInstall) throw UpdateException("Allow PixelHabit to install updates in Android settings.")
        val installer = packages.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(update.release.asset.size)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                update.file.inputStream().use { input ->
                    session.openWrite("base.apk", 0, update.release.asset.size).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                ensureActive()
                val saved = prefs.edit()
                    .putInt("session", sessionId)
                    .putLong("pending_version_code", update.versionCode)
                    .commit()
                if (!saved) throw IOException("Could not save update session")

                val result = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, UpdateInstallReceiver::class.java).putExtra("pixelhabit_session", sessionId),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            clearSession(sessionId)
            throw e
        }
        sessionId
    }

    fun isCurrentSession(id: Int): Boolean = prefs.getInt("session", -1) == id

    fun clearSession(id: Int) {
        if (isCurrentSession(id)) {
            prefs.edit().remove("session").remove("pending_version_code").apply()
        }
    }

    fun abandonCurrentSession() {
        val id = prefs.getInt("session", -1)
        if (id < 0) return
        runCatching { packages.packageInstaller.abandonSession(id) }
        clearSession(id)
    }

    fun installedUpdate(): String? {
        val target = prefs.getLong("pending_version_code", 0L)
        if (target <= 0L) return null
        val installed = installedPackage()
        return installed.versionName?.takeIf { installed.longVersionCode == target }
    }

    fun acknowledgeUpdate() {
        prefs.edit().remove("session").remove("pending_version_code").apply()
        File(cache, "update.apk").delete()
    }

    @Suppress("DEPRECATION")
    private fun installedPackage(): PackageInfo =
        packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)

    @Suppress("DEPRECATION")
    private fun validateApk(file: File, expectedVersion: ReleaseVersion): Long {
        val current = installedPackage()
        val archive = packages.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: throw UpdateException("Android couldn’t read the update APK.")
        if (archive.packageName != current.packageName ||
            archive.versionName?.let(ReleaseVersion::parse) != expectedVersion ||
            archive.longVersionCode <= current.longVersionCode
        ) {
            throw UpdateException("This APK isn’t an upgrade for this copy of PixelHabit.")
        }
        val installedSigners = current.signingInfo?.apkContentsSigners.orEmpty().toSet()
        val archiveSigners = archive.signingInfo?.apkContentsSigners.orEmpty().toSet()
        if (installedSigners.isEmpty() || archiveSigners != installedSigners) {
            throw UpdateException("The update is signed with a different key. This installation was left intact.")
        }
        return archive.longVersionCode
    }

    private fun connect(initial: URL, api: Boolean): HttpsURLConnection {
        var url = initial
        val hosts = if (api) {
            setOf("api.github.com")
        } else {
            setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
        }
        repeat(5) {
            if (url.protocol != "https" || url.host !in hosts || url.userInfo != null) {
                throw UpdateException("GitHub returned an unexpected download link.")
            }
            val connection = url.openConnection() as HttpsURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 12_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("User-Agent", "PixelHabit-Updates")
            if (api) connection.setRequestProperty("Accept", "application/vnd.github+json")
            try {
                if (connection.responseCode !in setOf(301, 302, 303, 307, 308)) return connection
                val location = connection.getHeaderField("Location") ?: throw IOException("Missing redirect")
                url = URL(url, location)
            } catch (e: Exception) {
                connection.disconnect()
                throw e
            }
            connection.disconnect()
        }
        throw UpdateException("GitHub returned too many redirects.")
    }
}
