package co.gorkem.namaz.util

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest

object UpdateDownloader {

    private const val TAG = "UpdateDownloader"

    fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        version: String,
        expectedSha256: String = ""
    ) {
        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (downloadManager == null) {
            fallbackToBrowser(appContext, downloadUrl)
            return
        }

        val fileName = "Namaz-$version.apk"

        val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
            setTitle("Namaz Vakitleri v$version")
            setDescription("Güncelleme indiriliyor...")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setMimeType("application/vnd.android.package-archive")
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }

        val downloadId = downloadManager.enqueue(request)

        val onComplete = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (id != downloadId) return

                unregisterSafely(appContext, this)

                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor = downloadManager.query(query)
                var successful = false
                cursor.use {
                    if (it.moveToFirst()) {
                        val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        successful = status == DownloadManager.STATUS_SUCCESSFUL
                    }
                }
                if (!successful) return

                if (!verifySha256(appContext, downloadManager, downloadId, fileName, expectedSha256)) {
                    Toast.makeText(appContext, "Güncelleme doğrulanamadı", Toast.LENGTH_LONG).show()
                    return
                }
                installApk(appContext, downloadManager, downloadId, fileName, downloadUrl)
            }
        }

        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(onComplete, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(onComplete, filter)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            unregisterSafely(appContext, onComplete)
        }, 30 * 60 * 1000L)
    }

    private fun unregisterSafely(context: Context, receiver: BroadcastReceiver) {
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun verifySha256(
        context: Context,
        downloadManager: DownloadManager,
        downloadId: Long,
        fileName: String,
        expectedSha256: String
    ): Boolean {
        val expected = expectedSha256.trim().lowercase()
        if (expected.isEmpty()) return true

        val candidates = mutableListOf<Uri>()
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = downloadManager.query(query)
        cursor.use {
            if (it.moveToFirst()) {
                val localUri = it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                if (!localUri.isNullOrBlank()) {
                    candidates += Uri.parse(localUri)
                }
            }
        }
        val file = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            fileName
        )
        if (file.exists()) candidates += Uri.fromFile(file)

        for (uri in candidates) {
            val digest = try {
                val md = MessageDigest.getInstance("SHA-256")
                val stream = if (uri.scheme == "file") {
                    File(uri.path!!).inputStream()
                } else {
                    context.contentResolver.openInputStream(uri)
                }
                stream?.use { input ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        md.update(buffer, 0, read)
                    }
                } ?: continue
                md.digest().joinToString("") { "%02x".format(it) }
            } catch (_: Exception) {
                continue
            }
            if (digest == expected) return true
        }
        return false
    }

    private fun installApk(
        context: Context,
        downloadManager: DownloadManager,
        downloadId: Long,
        fileName: String,
        fallbackUrl: String
    ) {
        val uri = downloadManager.getUriForDownloadedFile(downloadId)
        if (uri != null) {
            launchInstaller(context, uri)
            return
        }

        val file = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            fileName
        )
        if (file.exists()) {
            val fileUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            launchInstaller(context, fileUri)
            return
        }

        fallbackToBrowser(context, fallbackUrl)
    }

    private fun launchInstaller(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }

    fun requestInstallPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        if (context.packageManager.canRequestPackageInstalls()) return true

        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        Toast.makeText(context, "Bilinmeyen uygulama kurulumuna izin verin", Toast.LENGTH_LONG).show()
        return false
    }

    private fun fallbackToBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }
}
