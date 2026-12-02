package de.tadris.fitness.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import de.tadris.fitness.R

/** Resposta do instalador do Android à sessão aberta por [AppUpdater.install]. */
class UpdateInstallReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_FROM_USER = "from_user"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                } ?: return
                if (intent.getBooleanExtra(EXTRA_FROM_USER, false)) {
                    // o usuário tocou em "Atualizar": o app está aberto, mostra a confirmação direto
                    runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                } else {
                    AppUpdater.notify(context, context.getString(R.string.update_ready_title), context.getString(R.string.update_ready_text), confirm)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> {
                if (intent.getBooleanExtra(EXTRA_FROM_USER, false)) return
                AppUpdater.notify(context, context.getString(R.string.update_ready_title), context.getString(R.string.update_failed))
            }
        }
    }
}
