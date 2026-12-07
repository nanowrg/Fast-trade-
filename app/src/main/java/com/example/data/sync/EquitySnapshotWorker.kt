package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.network.BitgetSigner
import com.example.data.network.BitunixSigner
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.BitgetRepository
import com.example.data.repository.BitunixRepository
import com.example.data.repository.ExchangeApiException
import com.example.domain.model.EquityPoint
import com.example.domain.model.ExchangeId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Battery-friendly periodic background worker (every 15 min) that captures real live account
 * equity snapshots for configured exchanges even while the app is closed.
 */
class EquitySnapshotWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = UserPreferencesRepository(applicationContext)
    val boot = prefs.loadBootstrapPreferences()
    if (!boot.backgroundEquitySyncEnabled) return Result.success()

    // Hydrate signers in case Android spawned a fresh background process
    if (
      boot.bitgetCredentials.apiKey.isNotBlank() &&
        boot.bitgetCredentials.secretKey.isNotBlank() &&
        boot.bitgetCredentials.passphrase.isNotBlank()
    ) {
      BitgetSigner.updateManualCredentials(
        apiKey = boot.bitgetCredentials.apiKey,
        secretKey = boot.bitgetCredentials.secretKey,
        passphrase = boot.bitgetCredentials.passphrase,
      )
    }
    if (
      boot.bitunixCredentials.apiKey.isNotBlank() &&
        boot.bitunixCredentials.secretKey.isNotBlank()
    ) {
      BitunixSigner.updateCredentials(
        apiKey = boot.bitunixCredentials.apiKey,
        secretKey = boot.bitunixCredentials.secretKey,
      )
    }

    val bitgetReady = BitgetSigner.hasValidCredentials()
    val bitunixReady = BitunixSigner.hasValidCredentials()
    if (!bitgetReady && !bitunixReady) return Result.success()

    val now = System.currentTimeMillis()
    var hadTransientFailure = false

    coroutineScope {
      val bitgetJob =
        if (bitgetReady) {
          async {
            val repo = BitgetRepository()
            val bal = repo.fetchAccountBalance()
            bal
              .onSuccess { summary ->
                val equity =
                  summary.liveEquityUsdt
                    ?: run {
                      val open = repo.fetchOpenPositions(emptyMap()).getOrNull().orEmpty()
                      summary.availableUsdt + open.sumOf { it.marginUsed + it.unrealizedPnl }
                    }
                if (equity.isFinite() && equity >= 0.0) {
                  prefs.appendEquityPointFor(
                    ExchangeId.BITGET,
                    EquityPoint(timestampMillis = now, balanceUsdt = equity),
                  )
                }
              }
              .onFailure { err ->
                if (err !is ExchangeApiException || err.isRateLimit) hadTransientFailure = true
              }
          }
        } else null

      val bitunixJob =
        if (bitunixReady) {
          async {
            val repo = BitunixRepository()
            val bal = repo.fetchAccountBalance()
            bal
              .onSuccess { summary ->
                val equity =
                  summary.liveEquityUsdt
                    ?: run {
                      val open = repo.fetchOpenPositions(emptyMap()).getOrNull().orEmpty()
                      summary.availableUsdt + open.sumOf { it.marginUsed + it.unrealizedPnl }
                    }
                if (equity.isFinite() && equity >= 0.0) {
                  prefs.appendEquityPointFor(
                    ExchangeId.BITUNIX,
                    EquityPoint(timestampMillis = now, balanceUsdt = equity),
                  )
                }
              }
              .onFailure { err ->
                if (err !is ExchangeApiException || err.isRateLimit) hadTransientFailure = true
              }
          }
        } else null

      bitgetJob?.await()
      bitunixJob?.await()
    }

    return if (hadTransientFailure && runAttemptCount < 2) Result.retry() else Result.success()
  }
}

object EquitySyncScheduler {

  private const val UNIQUE_WORK_NAME = "quicktrade_equity_sync"

  fun updateSchedule(
    context: Context,
    hasAnyCredentials: Boolean,
    enabled: Boolean,
  ) {
    val workManager = WorkManager.getInstance(context.applicationContext)
    if (!hasAnyCredentials || !enabled) {
      workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
      return
    }

    val constraints =
      Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    val request =
      PeriodicWorkRequestBuilder<EquitySnapshotWorker>(15L, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()

    workManager.enqueueUniquePeriodicWork(
      UNIQUE_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }
}
