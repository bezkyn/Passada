package de.tadris.fitness.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import de.tadris.fitness.BuildConfig
import de.tadris.fitness.R
import de.tadris.fitness.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Atualização pelo GitHub Releases: busca a última versão, baixa o APK, confere o
 * SHA-256 e a assinatura (tem de ser a mesma chave do app instalado) e entrega ao
 * instalador do Android. Só existe nos APKs assinados do GitHub
 * ([BuildConfig.GITHUB_UPDATER]); builds do F-Droid ficam sem ele.
 */
object AppUpdater {
    private const val REPO = "bezkyn/Stride"
    const val PREF_AUTO = "updateAuto"
    private const val WORK = "stride-update-check"
    private const val CHANNEL = "updates"
    private const val NOTIF_ID = 4711

    val available: Boolean get() = BuildConfig.GITHUB_UPDATER

    data class Release(val version: String, val apkUrl: String, val shaUrl: String?, val pageUrl: String)

    sealed class InstallResult {
        object Started : InstallResult()
        object NeedsPermission : InstallResult()
        data class Failed(val message: String) : InstallResult()
    }

    fun isAuto(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PREF_AUTO, true)

    fun setAuto(context: Context, on: Boolean) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(PREF_AUTO, on).apply()
        schedule(context)
    }

    /** Agenda (ou cancela) a verificação diária, conforme a opção do usuário. */
    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        if (!available || !isAuto(context)) {
            wm.cancelUniqueWork(WORK)
            return
        }
        val req = PeriodicWorkRequestBuilder<UpdateWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(15, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** Última release publicada no GitHub, ou null se não houver APK nela. */
    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        val conn = open("https://api.github.com/repos/$REPO/releases/latest", "application/vnd.github+json")
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val json = Json.parseToJsonElement(body).jsonObject
        val tag = json["tag_name"]?.jsonPrimitive?.content ?: return@withContext null
        val assets = json["assets"]?.jsonArray?.map { it.jsonObject } ?: emptyList()
        fun url(a: JsonObject) = a["browser_download_url"]?.jsonPrimitive?.content
        fun name(a: JsonObject) = a["name"]?.jsonPrimitive?.content.orEmpty()
        val apk = assets.firstOrNull { name(it).endsWith(".apk") } ?: return@withContext null
        val sha = assets.firstOrNull { name(it) == name(apk) + ".sha256" }
        Release(
            version = tag.removePrefix("v"),
            apkUrl = url(apk) ?: return@withContext null,
            shaUrl = sha?.let { url(it) },
            pageUrl = json["html_url"]?.jsonPrimitive?.content ?: "https://github.com/$REPO/releases",
        )
    }

    /** true se [remote] for mais nova que [local] (compara 1.2.10 > 1.2.9). */
    fun isNewer(remote: String, local: String = BuildConfig.VERSION_NAME): Boolean {
        fun parts(v: String) = v.split('.', '-').map { it.toIntOrNull() ?: 0 }
        val a = parts(remote); val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Baixa o APK e confere hash, pacote, versão e assinatura. Lança exceção se algo não bater. */
    suspend fun download(context: Context, release: Release, onProgress: (Float) -> Unit = {}): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "stride-${release.version}.apk")
        val conn = open(release.apkUrl)
        val total = conn.contentLengthLong
        val digest = MessageDigest.getInstance("SHA-256")
        conn.inputStream.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n); digest.update(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        release.shaUrl?.let { url ->
            val expected = open(url).inputStream.bufferedReader().use { it.readText() }.trim().split(Regex("\\s+")).first().lowercase()
            if (expected != hash) { file.delete(); error("SHA-256 não confere") }
        }
        verifyApk(context, file)
        file
    }

    private fun verifyApk(context: Context, file: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(file.path, flags) ?: run { file.delete(); error("APK inválido") }
        val installed = pm.getPackageInfo(context.packageName, flags)
        if (archive.packageName != context.packageName) { file.delete(); error("Pacote diferente") }
        if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) { file.delete(); error("Versão não é mais nova") }
        if (signatures(archive) != signatures(installed)) { file.delete(); error("Assinatura diferente da instalada") }
    }

    private fun signatures(info: PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val s = info.signingInfo ?: return emptySet()
            if (s.hasMultipleSigners()) s.apkContentsSigners else s.signingCertificateHistory
        } else @Suppress("DEPRECATION") info.signatures
        return sigs.orEmpty().map { sig ->
            MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    /**
     * Entrega o APK ao instalador do sistema. A primeira atualização pede confirmação;
     * depois que o Stride passa a ser o instalador do app, o Android 12+ pode atualizar
     * sem perguntar.
     */
    fun install(context: Context, file: File, fromUser: Boolean): InstallResult {
        val pm = context.packageManager
        if (!pm.canRequestPackageInstalls()) return InstallResult.NeedsPermission
        return try {
            val installer = pm.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(file.length())
                if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                file.inputStream().use { input ->
                    session.openWrite("stride.apk", 0, file.length()).use { out ->
                        input.copyTo(out); session.fsync(out)
                    }
                }
                val intent = Intent(context, UpdateInstallReceiver::class.java).putExtra(UpdateInstallReceiver.EXTRA_FROM_USER, fromUser)
                val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
                session.commit(pi.intentSender)
            }
            InstallResult.Started
        } catch (e: Exception) {
            InstallResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    fun isMetered(context: Context): Boolean =
        context.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered ?: true

    /** Notificação de atualização; [action] abre a confirmação do instalador ou o app. */
    fun notify(context: Context, title: String, text: String, action: Intent? = null) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val target = action ?: Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_ABOUT)
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(context, NOTIF_ID, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(NOTIF_ID, n) }
    }

    private fun open(url: String, accept: String? = null): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Stride/${BuildConfig.VERSION_NAME}")
            if (accept != null) setRequestProperty("Accept", accept)
            if (responseCode !in 200..299) error("HTTP $responseCode")
        }
}
