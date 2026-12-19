package com.islambasics.app.core

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.islambasics.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tag: String,
    val version: String,
    val apkUrl: String?,
    val pageUrl: String,
    val notes: String,
    val sizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val latest: String) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: ReleaseInfo, val uri: Uri) : UpdateState
    data class Failed(val messageUr: String, val release: ReleaseInfo? = null) : UpdateState
}

/**
 * Updates straight from GitHub Releases (no Play Store):
 * checks releases/latest, downloads the .apk asset with DownloadManager,
 * then opens Android's installer.
 */
object Updater {

    /** "owner/repo" — filled in automatically by GitHub Actions at build time. */
    val repo: String = BuildConfig.GITHUB_REPO
    val currentVersion: String = BuildConfig.VERSION_NAME
    val repoUrl: String get() = "https://github.com/$repo"
    val releasesUrl: String get() = "$repoUrl/releases/latest"

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var checkedThisLaunch = false

    /** Quiet check once per app launch (used on the home screen). */
    suspend fun checkOnce() {
        if (checkedThisLaunch) return
        checkedThisLaunch = true
        check(quiet = true)
    }

    suspend fun check(quiet: Boolean = false) {
        val now = _state.value
        if (now is UpdateState.Checking || now is UpdateState.Downloading) return
        if (!quiet) _state.value = UpdateState.Checking
        val release = try {
            fetchLatest()
        } catch (e: Exception) {
            null
        }
        _state.value = when {
            release == null -> if (quiet) UpdateState.Idle else UpdateState.Failed("اپڈیٹ چیک نہیں ہو سکا۔ انٹرنیٹ چیک کر کے دوبارہ کوشش کریں۔")
            isNewer(release.version, currentVersion) -> UpdateState.Available(release)
            else -> if (quiet) UpdateState.Idle else UpdateState.UpToDate(release.version)
        }
    }

    private suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val conn = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "IslamBasics-Android")
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            if (tag.isBlank()) return@withContext null
            var apkUrl: String? = null
            var size = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        size = a.optLong("size")
                        break
                    }
                }
            }
            ReleaseInfo(
                tag = tag,
                version = tag.removePrefix("v").removePrefix("V"),
                apkUrl = apkUrl,
                pageUrl = json.optString("html_url", releasesUrl),
                notes = json.optString("body"),
                sizeBytes = size,
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Downloads the APK (progress in [state]) and then opens the installer. */
    suspend fun downloadAndInstall(context: Context, release: ReleaseInfo) {
        val url = release.apkUrl
        if (url.isNullOrBlank()) {
            openUrl(context, release.pageUrl)
            return
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val fileName = "IslamBasics-${release.version}.apk"
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { java.io.File(it, fileName).delete() }
        val id = try {
            dm.enqueue(
                DownloadManager.Request(Uri.parse(url))
                    .setTitle("Islam Basics ${release.version}")
                    .setDescription("اپڈیٹ ڈاؤن لوڈ ہو رہی ہے")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                    .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            )
        } catch (e: Exception) {
            _state.value = UpdateState.Failed("ڈاؤن لوڈ شروع نہیں ہو سکا۔", release)
            return
        }
        _state.value = UpdateState.Downloading(release, 0f)

        while (true) {
            delay(400)
            val cursor = dm.query(DownloadManager.Query().setFilterById(id)) ?: break
            val row: LongArray? = cursor.use {
                if (!it.moveToFirst()) {
                    null
                } else {
                    longArrayOf(
                        it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)).toLong(),
                        it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                        it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                    )
                }
            }
            if (row == null) {
                _state.value = UpdateState.Failed("ڈاؤن لوڈ منسوخ ہو گیا۔", release)
                return
            }
            val status = row[0].toInt()
            val done = row[1]
            val total = row[2]
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    val uri = dm.getUriForDownloadedFile(id)
                    if (uri == null) {
                        _state.value = UpdateState.Failed("فائل نہیں ملی۔", release)
                    } else {
                        _state.value = UpdateState.ReadyToInstall(release, uri)
                        install(context, uri)
                    }
                    return
                }
                DownloadManager.STATUS_FAILED -> {
                    _state.value = UpdateState.Failed("ڈاؤن لوڈ ناکام ہو گیا۔ دوبارہ کوشش کریں۔", release)
                    return
                }
                else -> {
                    val p = if (total > 0) done.toFloat() / total else 0f
                    _state.value = UpdateState.Downloading(release, p.coerceIn(0f, 1f))
                }
            }
        }
    }

    fun install(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            openUrl(context, releasesUrl)
        }
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareApp(context: Context) {
        val text = "اسلام کی بنیادی باتیں — وضو، غسل، نماز، جنازہ، عید اور تسبیح، اردو ترجمے اور آواز کے ساتھ۔ مفت ڈاؤن لوڈ کریں:\n$releasesUrl"
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching {
            context.startActivity(Intent.createChooser(send, "شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** "1.10.0" > "1.9.2"; ignores suffixes like "-beta". */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.split('.', '-', '+').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
