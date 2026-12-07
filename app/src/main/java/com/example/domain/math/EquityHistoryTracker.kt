package com.example.domain.math

import com.example.domain.model.ClosedTradeDelta
import com.example.domain.model.EquityPoint
import com.example.domain.model.EquityRange
import com.example.domain.model.ExposedRiskSummary
import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import kotlin.math.abs
import kotlin.math.max

/**
 * Pure domain calculations for continuous multi-resolution equity curve reconstruction
 * and aggregate open-position Stop Loss risk.
 */
object EquityHistoryTracker {

  private const val MAX_SERIES_RENDER_POINTS = 120
  private const val MAX_STORED_SNAPSHOTS = 360
  private const val SEVEN_DAYS_MILLIS = 7L * 24L * 3_600_000L
  private const val ONE_DAY_MILLIS = 24L * 3_600_000L
  private const val FOUR_HOURS_MILLIS = 4L * 3_600_000L
  private const val SNAPSHOT_LABEL_MATCH_WINDOW_MS = 12L * 60_000L

  /**
   * Compacts raw snapshots across 3 resolution tiers over 7 days so active scalping never evicts
   * multi-day background/session history while keeping DataStore payloads small (< 12 KB):
   * - 0..4h: high resolution (>= 15s spacing or >= $0.05 move)
   * - 4h..24h: 5-minute buckets
   * - 24h..7d: 15-minute buckets
   * - >7d: drops older points while retaining at most 1 pre-7d anchor
   */
  fun compactSnapshots(
    points: List<EquityPoint>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<EquityPoint> {
    if (points.isEmpty()) return emptyList()
    val valid =
      points
        .asSequence()
        .filter { it.timestampMillis > 0L && it.balanceUsdt.isFinite() && it.balanceUsdt >= 0.0 }
        .sortedBy { it.timestampMillis }
        .toList()
    if (valid.isEmpty()) return emptyList()

    val sevenDaysCutoff = nowMillis - SEVEN_DAYS_MILLIS
    val preWindowAnchor = valid.lastOrNull { it.timestampMillis < sevenDaysCutoff }
    val inWindow = valid.filter { it.timestampMillis >= sevenDaysCutoff }

    val oldBucketMap = LinkedHashMap<Long, EquityPoint>()
    val midBucketMap = LinkedHashMap<Long, EquityPoint>()
    val recentPoints = mutableListOf<EquityPoint>()

    val fourHoursCutoff = nowMillis - FOUR_HOURS_MILLIS
    val oneDayCutoff = nowMillis - ONE_DAY_MILLIS

    for (pt in inWindow) {
      when {
        pt.timestampMillis < oneDayCutoff -> {
          // 15-minute bucket
          val bucket = pt.timestampMillis / (15L * 60_000L)
          oldBucketMap[bucket] = pt
        }
        pt.timestampMillis < fourHoursCutoff -> {
          // 5-minute bucket
          val bucket = pt.timestampMillis / (5L * 60_000L)
          midBucketMap[bucket] = pt
        }
        else -> {
          val lastRecent = recentPoints.lastOrNull()
          val elapsed = if (lastRecent != null) pt.timestampMillis - lastRecent.timestampMillis else Long.MAX_VALUE
          val delta = if (lastRecent != null) abs(pt.balanceUsdt - lastRecent.balanceUsdt) else Double.MAX_VALUE
          if (lastRecent == null || elapsed >= 15_000L || delta >= 0.05) {
            recentPoints.add(pt)
          } else if (pt.label != null && lastRecent.label == null) {
            recentPoints[recentPoints.lastIndex] = pt
          }
        }
      }
    }

    val merged = ArrayList<EquityPoint>(oldBucketMap.size + midBucketMap.size + recentPoints.size + 1)
    if (preWindowAnchor != null) merged.add(preWindowAnchor)
    merged.addAll(oldBucketMap.values)
    merged.addAll(midBucketMap.values)
    merged.addAll(recentPoints)

    return if (merged.size > MAX_STORED_SNAPSHOTS) {
      downsamplePreservingImportant(merged, MAX_STORED_SNAPSHOTS)
    } else {
      merged
    }
  }

  /**
   * Builds a strictly real chronological equity curve combining:
   * - Real recorded foreground + background WorkManager equity snapshots [sessionPoints]
   * - Closed-position net profit history [closedDeltas] to backfill pre-snapshot history & gap steps
   * - Live real-time account equity [currentEquityUsdt]
   */
  fun buildCurve(
    currentEquityUsdt: Double?,
    closedDeltas: List<ClosedTradeDelta>,
    sessionPoints: List<EquityPoint>,
    range: EquityRange,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<EquityPoint> {
    val cleanSnapshots =
      sessionPoints
        .asSequence()
        .filter { it.timestampMillis in 1L..nowMillis && it.balanceUsdt.isFinite() && it.balanceUsdt >= 0.0 }
        .sortedBy { it.timestampMillis }
        .distinctBy { it.timestampMillis }
        .toMutableList()

    if (currentEquityUsdt == null || !currentEquityUsdt.isFinite()) {
      return filterByRange(cleanSnapshots, range, nowMillis)
    }

    val validTrades =
      closedDeltas
        .asSequence()
        .filter { it.closedAtMillis in 1L..nowMillis && it.netProfitUsdt.isFinite() }
        .sortedBy { it.closedAtMillis }
        .toList()

    val earliestSnapshot = cleanSnapshots.firstOrNull()
    val combined = ArrayList<EquityPoint>(cleanSnapshots.size + validTrades.size + 2)

    // 1. Backfill closed trades that occurred BEFORE the earliest recorded snapshot
    // (or reconstruct all trades backwards from currentEquityUsdt when no snapshots exist yet).
    val tradesBeforeSnapshots =
      if (earliestSnapshot != null) {
        validTrades.filter { it.closedAtMillis < earliestSnapshot.timestampMillis }
      } else {
        validTrades
      }

    if (tradesBeforeSnapshots.isNotEmpty()) {
      val anchorAfterTrades = earliestSnapshot?.balanceUsdt ?: currentEquityUsdt
      var runningEquity = anchorAfterTrades
      val backfilled = ArrayList<EquityPoint>(tradesBeforeSnapshots.size + 1)
      for (trade in tradesBeforeSnapshots.asReversed()) {
        val afterTrade = runningEquity.coerceAtLeast(0.0)
        backfilled.add(
          EquityPoint(
            timestampMillis = trade.closedAtMillis,
            balanceUsdt = afterTrade,
            label = formatTradeLabel(trade),
          )
        )
        runningEquity -= trade.netProfitUsdt
      }
      val oldestTime = tradesBeforeSnapshots.first().closedAtMillis
      backfilled.add(
        EquityPoint(
          timestampMillis = (oldestTime - 60_000L).coerceAtLeast(1L),
          balanceUsdt = runningEquity.coerceAtLeast(0.0),
          label = "Inicio historial",
        )
      )
      combined.addAll(backfilled.asReversed())
    }

    // 2. Preserve all real recorded foreground & background snapshots, annotating snapshots
    // near a closed trade so scrubbing shows the trade PnL context.
    if (cleanSnapshots.isNotEmpty()) {
      val tradesDuringSnapshots =
        validTrades.filter { it.closedAtMillis >= cleanSnapshots.first().timestampMillis }

      val unmatchedGapTrades = mutableListOf<ClosedTradeDelta>()
      for (trade in tradesDuringSnapshots) {
        var bestIdx = -1
        var bestDiff = Long.MAX_VALUE
        for (i in cleanSnapshots.indices) {
          val diff = abs(cleanSnapshots[i].timestampMillis - trade.closedAtMillis)
          if (diff < bestDiff) {
            bestDiff = diff
            bestIdx = i
          }
        }
        if (bestIdx >= 0 && bestDiff <= SNAPSHOT_LABEL_MATCH_WINDOW_MS) {
          val existing = cleanSnapshots[bestIdx]
          if (existing.label == null) {
            cleanSnapshots[bestIdx] = existing.copy(label = formatTradeLabel(trade))
          }
        } else {
          unmatchedGapTrades.add(trade)
        }
      }

      combined.addAll(cleanSnapshots)

      // 3. Reconstruct any closed trade that happened in an offline gap (>12 min without snapshots)
      for (gapTrade in unmatchedGapTrades) {
        val nextSnapshot = cleanSnapshots.firstOrNull { it.timestampMillis > gapTrade.closedAtMillis }
        val nextEquity = nextSnapshot?.balanceUsdt ?: currentEquityUsdt
        val nextLimitTs = nextSnapshot?.timestampMillis ?: nowMillis
        val interveningSum =
          tradesDuringSnapshots
            .filter {
              it.closedAtMillis > gapTrade.closedAtMillis && it.closedAtMillis <= nextLimitTs
            }
            .sumOf { it.netProfitUsdt }
        val equityAtTrade = (nextEquity - interveningSum).coerceAtLeast(0.0)
        combined.add(
          EquityPoint(
            timestampMillis = gapTrade.closedAtMillis,
            balanceUsdt = equityAtTrade,
            label = formatTradeLabel(gapTrade),
          )
        )
      }
    }

    val chronological = combined.sortedBy { it.timestampMillis }

    // 4. Filter to selected window while keeping an anchor point right before cutoff if available
    val cutoff = nowMillis - range.durationMillis
    val filtered = filterByRange(chronological, range, nowMillis).toMutableList()
    if (filtered.isEmpty() && chronological.isNotEmpty()) {
      filtered.add(
        EquityPoint(
          timestampMillis = cutoff.coerceAtLeast(chronological.last().timestampMillis),
          balanceUsdt = chronological.last().balanceUsdt,
          label = "Inicio ${range.label}",
        )
      )
    }

    // 5. Always end with live real-time equity point
    val lastPt = filtered.lastOrNull()
    if (
      lastPt == null ||
        nowMillis - lastPt.timestampMillis >= 1_000L ||
        abs(lastPt.balanceUsdt - currentEquityUsdt) > 1e-6
    ) {
      filtered.add(
        EquityPoint(
          timestampMillis = nowMillis,
          balanceUsdt = currentEquityUsdt,
          label = "En vivo",
        )
      )
    }

    return if (filtered.size > MAX_SERIES_RENDER_POINTS) {
      downsamplePreservingImportant(filtered, MAX_SERIES_RENDER_POINTS)
    } else {
      filtered
    }
  }

  private fun formatTradeLabel(trade: ClosedTradeDelta): String {
    val sign = if (trade.netProfitUsdt >= 0.0) "+" else "-"
    val pnlFmt = QuickTradeCalculator.formatUsdt(abs(trade.netProfitUsdt))
    return "${trade.symbol} $sign$$pnlFmt"
  }

  private fun downsamplePreservingImportant(
    points: List<EquityPoint>,
    targetSize: Int,
  ): List<EquityPoint> {
    if (points.size <= targetSize || targetSize < 3) return points
    val result = ArrayList<EquityPoint>(targetSize)
    val lastIdx = points.lastIndex
    val step = (points.size - 1).toDouble() / (targetSize - 1).toDouble()
    var lastAddedIndex = -1
    for (i in 0 until targetSize) {
      val idx =
        when (i) {
          0 -> 0
          targetSize - 1 -> lastIdx
          else -> (i * step).toInt().coerceIn(0, lastIdx)
        }
      if (idx != lastAddedIndex) {
        // Prefer any labeled point in the skipped window so trade annotations aren't lost
        val windowStart = (lastAddedIndex + 1).coerceAtMost(idx)
        val labeledInWindow =
          if (idx > windowStart) {
            points.subList(windowStart, idx).lastOrNull { it.label != null }
          } else null
        result.add(labeledInWindow ?: points[idx])
        lastAddedIndex = idx
      }
    }
    if (result.lastOrNull()?.timestampMillis != points.last().timestampMillis) {
      result[result.lastIndex] = points.last()
    }
    return result
  }

  private fun filterByRange(
    points: List<EquityPoint>,
    range: EquityRange,
    nowMillis: Long,
  ): List<EquityPoint> {
    if (points.isEmpty()) return emptyList()
    val cutoff = nowMillis - range.durationMillis
    val sorted = points.sortedBy { it.timestampMillis }
    val inWindow = sorted.filter { it.timestampMillis >= cutoff }
    if (inWindow.isNotEmpty()) {
      val anchor = sorted.lastOrNull { it.timestampMillis < cutoff }
      return if (anchor != null) listOf(anchor.copy(timestampMillis = cutoff)) + inWindow else inWindow
    }
    return emptyList()
  }

  /**
   * Computes total USDT & % capital at risk if every open position with a Stop Loss hits its SL simultaneously.
   */
  fun computeExposedRisk(
    positions: List<OpenPosition>,
    referenceBalanceUsdt: Double?,
  ): ExposedRiskSummary? {
    if (positions.isEmpty()) return null
    var totalRiskUsdt = 0.0
    var unprotectedCount = 0
    var slCount = 0

    for (pos in positions) {
      val sl = pos.stopLossPrice
      if (sl == null || sl <= 0.0 || pos.size <= 0.0) {
        unprotectedCount++
        continue
      }
      slCount++
      val lossAtSl =
        when (pos.direction) {
          TradeDirection.LONG -> max(0.0, (pos.entryPrice - sl) * pos.size)
          TradeDirection.SHORT -> max(0.0, (sl - pos.entryPrice) * pos.size)
        }
      totalRiskUsdt += lossAtSl
    }

    val riskPct =
      referenceBalanceUsdt
        ?.takeIf { it > 0.0 }
        ?.let { (totalRiskUsdt / it) * 100.0 }

    return ExposedRiskSummary(
      totalSlRiskUsdt = totalRiskUsdt,
      totalSlRiskPct = riskPct,
      unprotectedCount = unprotectedCount,
      allProtectedInProfit = unprotectedCount == 0 && slCount > 0 && totalRiskUsdt <= 0.01,
    )
  }
}
