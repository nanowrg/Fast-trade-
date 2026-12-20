package com.example.domain.math

import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionMetricsCalculatorTest {

  private fun samplePosition(
    direction: TradeDirection,
    size: Double = 2.0,
    entryPrice: Double = 100.0,
    markPrice: Double? = 105.0,
    unrealizedPnl: Double = 10.0,
    stopLossPrice: Double? = null,
    takeProfitPrice: Double? = null,
    breakEvenPrice: Double? = null,
  ) =
    OpenPosition(
      id = "pos-1",
      symbol = "SOLUSDT",
      direction = direction,
      size = size,
      entryPrice = entryPrice,
      markPrice = markPrice,
      unrealizedPnl = unrealizedPnl,
      marginUsed = 20.0,
      leverage = 10,
      liquidationPrice = if (direction == TradeDirection.LONG) 90.0 else 110.0,
      breakEvenPrice = breakEvenPrice,
      isBreakEvenExchangeNative = true,
      stopLossPrice = stopLossPrice,
      takeProfitPrice = takeProfitPrice,
      openedAtMillis = 0L,
      pricePlace = 2,
      volumePlace = 2,
    )

  @Test
  fun analyze_longWithSlAndTp_computesRiskRewardAndRMultiple() {
    val position =
      samplePosition(
        direction = TradeDirection.LONG,
        size = 2.0,
        entryPrice = 100.0,
        markPrice = 102.5,
        unrealizedPnl = 5.0,
        stopLossPrice = 95.0,
        takeProfitPrice = 115.0,
        breakEvenPrice = 100.2,
      )

    val analytics = PositionMetricsCalculator.analyze(position)

    assertEquals(-10.0, analytics.signedPnlAtSlUsdt!!, 1e-6)
    assertEquals(30.0, analytics.signedPnlAtTpUsdt!!, 1e-6)
    assertEquals(3.0, analytics.riskRewardRatio!!, 1e-6)
    assertEquals(0.5, analytics.rMultiple!!, 1e-6)
    assertFalse(analytics.isSlProtected)
    assertFalse(analytics.isSlAboveBe)
    assertEquals(205.0, analytics.notionalUsdt, 1e-6)
  }

  @Test
  fun analyze_longWithSlMovedAboveBe_marksProtectedAndClearsRMultiple() {
    val position =
      samplePosition(
        direction = TradeDirection.LONG,
        size = 1.5,
        entryPrice = 100.0,
        markPrice = 108.0,
        unrealizedPnl = 12.0,
        stopLossPrice = 102.0,
        takeProfitPrice = 112.0,
        breakEvenPrice = 100.5,
      )

    val analytics = PositionMetricsCalculator.analyze(position)

    assertEquals(3.0, analytics.signedPnlAtSlUsdt!!, 1e-6)
    assertEquals(18.0, analytics.signedPnlAtTpUsdt!!, 1e-6)
    assertNull(analytics.riskRewardRatio)
    assertNull(analytics.rMultiple)
    assertTrue(analytics.isSlProtected)
    assertTrue(analytics.isSlAboveBe)
  }

  @Test
  fun analyze_longWithSlAtEntry_marksProtectedNotAboveBe() {
    val position =
      samplePosition(
        direction = TradeDirection.LONG,
        entryPrice = 100.0,
        stopLossPrice = 100.0,
        breakEvenPrice = 100.2,
      )

    val analytics = PositionMetricsCalculator.analyze(position)

    assertEquals(0.0, analytics.signedPnlAtSlUsdt!!, 1e-6)
    assertTrue(analytics.isSlProtected)
    assertFalse(analytics.isSlAboveBe)
    assertNull(analytics.rMultiple)
  }

  @Test
  fun analyze_shortUnprotectedAndProtected_computesCorrectly() {
    val unprotected =
      samplePosition(
        direction = TradeDirection.SHORT,
        size = 4.0,
        entryPrice = 100.0,
        markPrice = 98.0,
        unrealizedPnl = 8.0,
        stopLossPrice = 104.0,
        takeProfitPrice = 90.0,
        breakEvenPrice = 99.8,
      )
    val a1 = PositionMetricsCalculator.analyze(unprotected)
    assertEquals(-16.0, a1.signedPnlAtSlUsdt!!, 1e-6)
    assertEquals(40.0, a1.signedPnlAtTpUsdt!!, 1e-6)
    assertEquals(2.5, a1.riskRewardRatio!!, 1e-6)
    assertEquals(0.5, a1.rMultiple!!, 1e-6)
    assertFalse(a1.isSlProtected)
    assertFalse(a1.isSlAboveBe)

    val protected =
      unprotected.copy(
        stopLossPrice = 99.0,
      )
    val a2 = PositionMetricsCalculator.analyze(protected)
    assertEquals(4.0, a2.signedPnlAtSlUsdt!!, 1e-6)
    assertTrue(a2.isSlProtected)
    assertTrue(a2.isSlAboveBe)
    assertNull(a2.rMultiple)
  }

  @Test
  fun analyze_withoutStopLoss_returnsNullRiskFields() {
    val position =
      samplePosition(
        direction = TradeDirection.LONG,
        entryPrice = 100.0,
        stopLossPrice = null,
        takeProfitPrice = 110.0,
      )

    val analytics = PositionMetricsCalculator.analyze(position)

    assertNull(analytics.signedPnlAtSlUsdt)
    assertNotNull(analytics.signedPnlAtTpUsdt)
    assertEquals(20.0, analytics.signedPnlAtTpUsdt!!, 1e-6)
    assertNull(analytics.riskRewardRatio)
    assertNull(analytics.rMultiple)
    assertFalse(analytics.isSlProtected)
    assertFalse(analytics.isSlAboveBe)
  }

  @Test
  fun estimatePnlAndSignedMovePct_handleLongAndShortAndInvalidInputs() {
    val longPos = samplePosition(direction = TradeDirection.LONG, size = 3.0, entryPrice = 200.0)
    assertEquals(30.0, PositionMetricsCalculator.estimatePnlAtPrice(longPos, 210.0), 1e-6)
    assertEquals(-15.0, PositionMetricsCalculator.estimatePnlAtPrice(longPos, 195.0), 1e-6)
    assertEquals(5.0, PositionMetricsCalculator.signedMovePct(longPos, 210.0), 1e-6)
    assertEquals(-2.5, PositionMetricsCalculator.signedMovePct(longPos, 195.0), 1e-6)

    val shortPos = samplePosition(direction = TradeDirection.SHORT, size = 3.0, entryPrice = 200.0)
    assertEquals(30.0, PositionMetricsCalculator.estimatePnlAtPrice(shortPos, 190.0), 1e-6)
    assertEquals(-15.0, PositionMetricsCalculator.estimatePnlAtPrice(shortPos, 205.0), 1e-6)
    assertEquals(5.0, PositionMetricsCalculator.signedMovePct(shortPos, 190.0), 1e-6)
    assertEquals(-2.5, PositionMetricsCalculator.signedMovePct(shortPos, 205.0), 1e-6)

    assertEquals(0.0, PositionMetricsCalculator.estimatePnlAtPrice(longPos, 0.0), 1e-6)
    assertEquals(0.0, PositionMetricsCalculator.estimatePnlAtPrice(longPos, Double.NaN), 1e-6)
    assertEquals(0.0, PositionMetricsCalculator.signedMovePct(longPos, Double.POSITIVE_INFINITY), 1e-6)
  }

  @Test
  fun formatDuration_formatsAllRanges() {
    val now = 1_000_000_000L
    assertEquals("--", PositionMetricsCalculator.formatDuration(0L, now))
    assertEquals("<1m", PositionMetricsCalculator.formatDuration(now - 30_000L, now))
    assertEquals("<1m", PositionMetricsCalculator.formatDuration(now + 10_000L, now))
    assertEquals("14m", PositionMetricsCalculator.formatDuration(now - 14 * 60_000L, now))
    assertEquals("2h 08m", PositionMetricsCalculator.formatDuration(now - (2 * 60 + 8) * 60_000L, now))
    assertEquals("1d 4h", PositionMetricsCalculator.formatDuration(now - (28 * 60 + 15) * 60_000L, now))
  }
}
