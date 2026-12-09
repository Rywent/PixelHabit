package com.rywent.pixelhabit.updates

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow

internal data class UpdateInstallResult(val sessionId: Int, val status: Int, val confirmation: Intent?)

internal val updateInstallResults = MutableSharedFlow<UpdateInstallResult>(replay = 1, extraBufferCapacity = 1)

class UpdateInstallReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getIntExtra("pixelhabit_session", -1)
        if (sessionId < 0 || !intent.hasExtra(PackageInstaller.EXTRA_STATUS)) return

        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val confirmation = if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        }
        updateInstallResults.tryEmit(UpdateInstallResult(sessionId, status, confirmation))
    }
}
