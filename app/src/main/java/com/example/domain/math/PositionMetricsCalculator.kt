package com.example.domain.math

import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import kotlin.math.abs

/**
 * Computed risk, reward, duration, and Stop-Loss protection metrics for an open futures position.
 */
data class PositionAnalytics(
  val signedPnlAtSlUsdt: Double?,
  val signedPnlAtTpUsdt: Double?,
  val riskRewardRatio: Double?,
  val rMultiple: Double?,
  val isSlProtected: Boolean,
  val isSlAboveBe: Boolean,
  val notionalUsdt: Double,
)

object PositionMetricsCalculator {

  private const val ZERO_TOLERANCE_RATIO = 1e-6

  fun analyze(position: OpenPosition): PositionAnalytics {
    val entry = position.entryPrice
    val size = position.size
    val mark = position.markPrice?.takeIf { it > 0.0 } ?: entry
    val sl = position.stopLossPrice?.takeIf { it > 0.0 }
    val tp = position.takeProfitPrice?.takeIf { it > 0.0 }
    val be = position.breakEvenPrice?.takeIf { it > 0.0 }

    val signedPnlAtSl =
      if (sl != null && size > 0.0 && entry > 0.0) {
        estimatePnlAtPrice(position, sl)
      } else null

    val signedPnlAtTp =
      if (tp != null && size > 0.0 && entry > 0.0) {
        estimatePnlAtPrice(position, tp)
      } else null

    val isSlProtected =
      if (sl != null && entry > 0.0) {
        val tol = entry * ZERO_TOLERANCE_RATIO
        when (position.direction) {
          TradeDirection.LONG -> sl >= entry - tol
          TradeDirection.SHORT -> sl <= entry + tol
        }
      } else false

    val isSlAboveBe =
      if (sl != null && be != null && be > 0.0) {
        val tol = be * ZERO_TOLERANCE_RATIO
        when (position.direction) {
          TradeDirection.LONG -> sl >= be - tol
          TradeDirection.SHORT -> sl <= be + tol
        }
      } else false

    // Planned 1R risk only exists when SL is still on the losing side of Entry.
    val oneRUsdt =
      signedPnlAtSl?.takeIf { it < -0.0001 }?.let { abs(it) }

    val rMultiple =
      if (oneRUsdt != null && oneRUsdt > 0.0) {
        position.unrealizedPnl / oneRUsdt
      } else null

    val riskRewardRatio =
      if (oneRUsdt != null && oneRUsdt > 0.0 && signedPnlAtTp != null && signedPnlAtTp > 0.0) {
        signedPnlAtTp / oneRUsdt
      } else null

    val notional = (size * mark).coerceAtLeast(0.0)

    return PositionAnalytics(
      signedPnlAtSlUsdt = signedPnlAtSl,
      signedPnlAtTpUsdt = signedPnlAtTp,
      riskRewardRatio = riskRewardRatio,
      rMultiple = rMultiple,
      isSlProtected = isSlProtected,
      isSlAboveBe = isSlAboveBe,
      notionalUsdt = notional,
    )
  }

  /**
   * Raw directional PnL (before fees/funding) if the position closes at [targetPrice].
   */
  fun estimatePnlAtPrice(position: OpenPosition, targetPrice: Double): Double {
    if (!targetPrice.isFinite() || targetPrice <= 0.0 || position.size <= 0.0) return 0.0
    return when (position.direction) {
      TradeDirection.LONG -> (targetPrice - position.entryPrice) * position.size
      TradeDirection.SHORT -> (position.entryPrice - targetPrice) * position.size
    }
  }

  /**
   * Signed percentage move relative to Entry in the direction of the trade (positive = favorable).
   */
  fun signedMovePct(position: OpenPosition, targetPrice: Double): Double {
    val entry = position.entryPrice
    if (!targetPrice.isFinite() || entry <= 0.0) return 0.0
    val raw = ((targetPrice - entry) / entry) * 100.0
    return when (position.direction) {
      TradeDirection.LONG -> raw
      TradeDirection.SHORT -> -raw
    }
  }

  /**
   * Compact human-readable elapsed duration since [openedAtMillis].
   */
  fun formatDuration(openedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (openedAtMillis <= 0L) return "--"
    val elapsedMs = (nowMillis - openedAtMillis).coerceAtLeast(0L)
    val totalMinutes = elapsedMs / 60_000L
    if (totalMinutes < 1L) return "<1m"
    val totalHours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    val days = totalHours / 24L
    val hours = totalHours % 24L
    return when {
      days > 0L -> "${days}d ${hours}h"
      totalHours > 0L -> "${totalHours}h ${minutes.toString().padStart(2, '0')}m"
      else -> "${totalMinutes}m"
    }
  }
}
