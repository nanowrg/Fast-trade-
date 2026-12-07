package com.example.domain.math

import com.example.domain.model.ClosedTradeDelta
import com.example.domain.model.EquityPoint
import com.example.domain.model.EquityRange
import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EquityHistoryTrackerTest {

  private fun position(
    direction: TradeDirection,
    entry: Double,
    sl: Double?,
    size: Double,
  ) =
    OpenPosition(
      id = "BTCUSDT_${direction.name}",
      symbol = "BTCUSDT",
      direction = direction,
      size = size,
      entryPrice = entry,
      markPrice = entry,
      unrealizedPnl = 0.0,
      marginUsed = 50.0,
      leverage = 10,
      liquidationPrice = null,
      breakEvenPrice = entry,
      isBreakEvenExchangeNative = true,
      stopLossPrice = sl,
      pricePlace = 1,
      volumePlace = 3,
    )

  @Test
  fun `buildCurve reconstructs equity backwards accurately from closed trades`() {
    val now = 1_000_000_000L
    val closed =
      listOf(
        ClosedTradeDelta(closedAtMillis = now - 3_600_000L, netProfitUsdt = 25.0, symbol = "BTCUSDT"),
        ClosedTradeDelta(closedAtMillis = now - 7_200_000L, netProfitUsdt = -10.0, symbol = "ETHUSDT"),
      )

    val curve =
      EquityHistoryTracker.buildCurve(
        currentEquityUsdt = 515.0,
        closedDeltas = closed,
        sessionPoints = emptyList(),
        range = EquityRange.DAY_24H,
        nowMillis = now,
      )

    // Initial before -10 and +25 should be 500.0 -> 490.0 -> 515.0 -> live 515.0
    assertTrue(curve.size >= 3)
    assertEquals(500.0, curve.first().balanceUsdt, 1e-6)
    assertEquals(490.0, curve[1].balanceUsdt, 1e-6)
    assertEquals(515.0, curve.last().balanceUsdt, 1e-6)
  }

  @Test
  fun `buildCurve preserves recorded multi-day snapshots even after a new trade closes`() {
    val now = 10_000_000_000L
    val snapshots =
      listOf(
        EquityPoint(timestampMillis = now - 12L * 3_600_000L, balanceUsdt = 480.0),
        EquityPoint(timestampMillis = now - 6L * 3_600_000L, balanceUsdt = 495.5),
        EquityPoint(timestampMillis = now - 30L * 60_000L, balanceUsdt = 520.0),
      )
    val closed =
      listOf(
        ClosedTradeDelta(
          closedAtMillis = now - 24L * 3_600_000L,
          netProfitUsdt = 30.0,
          symbol = "SOLUSDT",
        ),
        ClosedTradeDelta(
          closedAtMillis = now - 28L * 60_000L,
          netProfitUsdt = 24.5,
          symbol = "BTCUSDT",
        ),
      )

    val curve =
      EquityHistoryTracker.buildCurve(
        currentEquityUsdt = 522.0,
        closedDeltas = closed,
        sessionPoints = snapshots,
        range = EquityRange.WEEK_7D,
        nowMillis = now,
      )

    // Pre-snapshot backfill: 480 - 30 = 450
    assertEquals(450.0, curve.first().balanceUsdt, 1e-6)
    // Intermediate recorded snapshot (495.5) must NOT be discarded when a newer trade closed
    assertTrue(curve.any { kotlin.math.abs(it.balanceUsdt - 495.5) < 1e-6 })
    // Snapshot near -28m BTCUSDT close gets annotated
    assertTrue(curve.any { it.label?.contains("BTCUSDT") == true })
    assertEquals(522.0, curve.last().balanceUsdt, 1e-6)
  }

  @Test
  fun `compactSnapshots keeps multi-resolution buckets over 7 days and drops expired points`() {
    val now = 10_000_000_000L
    val points =
      listOf(
        EquityPoint(now - 9L * 24L * 3_600_000L, 400.0), // oldest >7d (dropped when newer anchor exists)
        EquityPoint(now - 8L * 24L * 3_600_000L, 410.0), // kept as pre-7d anchor
        EquityPoint(now - 3L * 24L * 3_600_000L, 450.0), // 15m bucket 1
        EquityPoint(now - 3L * 24L * 3_600_000L + 60_000L, 452.0), // same 15m bucket -> replaces
        EquityPoint(now - 10L * 3_600_000L, 470.0), // 5m bucket
        EquityPoint(now - 2L * 60_000L, 500.0), // recent
        EquityPoint(now - 1L * 60_000L, 501.0), // recent >=15s apart -> kept
      )

    val compacted = EquityHistoryTracker.compactSnapshots(points, nowMillis = now)

    assertFalse(compacted.any { it.balanceUsdt == 400.0 })
    assertTrue(compacted.any { it.balanceUsdt == 410.0 })
    assertFalse(compacted.any { it.balanceUsdt == 450.0 })
    assertTrue(compacted.any { it.balanceUsdt == 452.0 })
    assertTrue(compacted.any { it.balanceUsdt == 470.0 })
    assertTrue(compacted.any { it.balanceUsdt == 500.0 })
    assertTrue(compacted.any { it.balanceUsdt == 501.0 })
  }

  @Test
  fun `computeExposedRisk sums SL losses across open positions and flags profit-locked SL`() {
    assertNull(EquityHistoryTracker.computeExposedRisk(emptyList(), 500.0))

    val longAtRisk = position(TradeDirection.LONG, entry = 90_000.0, sl = 89_000.0, size = 0.01) // $10 risk
    val shortAtRisk = position(TradeDirection.SHORT, entry = 3_000.0, sl = 3_100.0, size = 0.1) // $10 risk
    val summary = EquityHistoryTracker.computeExposedRisk(listOf(longAtRisk, shortAtRisk), 1_000.0)
    assertNotNull(summary)
    assertEquals(20.0, summary!!.totalSlRiskUsdt, 1e-6)
    assertEquals(2.0, summary.totalSlRiskPct ?: 0.0, 1e-6)
    assertEquals(0, summary.unprotectedCount)
    assertFalse(summary.allProtectedInProfit)

    // SL moved above entry on LONG -> 0 risk, protected
    val protectedLong = position(TradeDirection.LONG, entry = 90_000.0, sl = 90_500.0, size = 0.01)
    val protectedSummary = EquityHistoryTracker.computeExposedRisk(listOf(protectedLong), 1_000.0)
    assertNotNull(protectedSummary)
    assertEquals(0.0, protectedSummary!!.totalSlRiskUsdt, 1e-6)
    assertTrue(protectedSummary.allProtectedInProfit)
  }
}
