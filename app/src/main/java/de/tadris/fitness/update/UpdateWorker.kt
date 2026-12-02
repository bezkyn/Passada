package de.tadris.fitness.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.tadris.fitness.R

/**
 * Verificação periódica (a cada 12 h, com internet). Se houver versão nova: no Wi-Fi
 * baixa e instala; em rede móvel só avisa, para não gastar o plano de dados.
 */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!AppUpdater.available || !AppUpdater.isAuto(ctx)) return Result.success()
        val release = runCatching { AppUpdater.latest() }.getOrNull() ?: return Result.success()
        if (!AppUpdater.isNewer(release.version)) return Result.success()
        val title = ctx.getString(R.string.update_available_title, release.version)
        if (AppUpdater.isMetered(ctx)) {
            AppUpdater.notify(ctx, title, ctx.getString(R.string.update_available_metered))
            return Result.success()
        }
        return try {
            val file = AppUpdater.download(ctx, release)
            when (AppUpdater.install(ctx, file, fromUser = false)) {
                AppUpdater.InstallResult.Started -> Unit
                AppUpdater.InstallResult.NeedsPermission ->
                    AppUpdater.notify(ctx, title, ctx.getString(R.string.update_needs_permission))
                is AppUpdater.InstallResult.Failed ->
                    AppUpdater.notify(ctx, title, ctx.getString(R.string.update_failed))
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
