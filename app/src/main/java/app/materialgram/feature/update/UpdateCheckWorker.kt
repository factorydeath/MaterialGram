package app.materialgram.feature.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.materialgram.core.logging.AppLog
import app.materialgram.ota.AppUpdater
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** Запасная проверка, когда процесса нет: у WorkManager минимальный период 15 минут. */
class UpdateCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        return try {
            AppLog.section("UpdateCheckWorker", "checking updates")
            val info = AppUpdater(applicationContext, CoroutineScope(Dispatchers.IO), materialgramOtaConfig()).peek()
            if (info != null) {
                AppLog.i(TAG, "update available: ${info.versionName}")
                UpdateNotifier.notifyOnce(applicationContext, info)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLog.e(TAG, "update check failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "UpdateCheckWorker"

        fun schedule(ctx: Context) {
            try {
                val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                    "materialgram-update-check",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    req,
                )
            } catch (e: Throwable) {
                AppLog.e(TAG, "cannot schedule periodic update check", e)
            }
        }
    }
}
