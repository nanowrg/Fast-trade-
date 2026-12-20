package com.example.domain.math

import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionChartMathTest {

  private fun samplePos(
    direction: TradeDirection = TradeDirection.LONG,
    entry: Double = 100.0,
    mark: Double = 101.0,
    sl: Double? = 98.0,
    tp: Double? = 106.0,
    be: Double? = 100.12,
  ) =
    OpenPosition(
      id = "p-1",
      symbol = "SOLUSDT",
      direction = direction,
      size = 1.0,
      entryPrice = entry,
      markPrice = mark,
      unrealizedPnl = if (direction == TradeDirection.LONG) mark - entry else entry - mark,
      marginUsed = 10.0,
      leverage = 10,
      liquidationPrice = if (direction == TradeDirection.LONG) 90.0 else 110.0,
      breakEvenPrice = be,
      isBreakEvenExchangeNative = true,
      stopLossPrice = sl,
      takeProfitPrice = tp,
      openedAtMillis = 0L,
      pricePlace = 2,
      volumePlace = 2,
    )

  @Test
  fun mergeLivePriceIntoCandles_updatesTrailingCandleAndRejectsOutliers() {
    val base =
      listOf(
        CandlePoint(1_000L, open = 100.0, high = 101.0, low = 99.5, close = 100.5, volume = 10.0),
        CandlePoint(2_000L, open = 100.5, high = 102.0, low = 100.0, close = 101.0, volume = 15.0),
      )

    val raised = PositionChartMath.mergeLivePriceIntoCandles(base, markPrice = 103.5)
    assertEquals(103.5, raised.last().close, 1e-9)
    assertEquals(103.5, raised.last().high, 1e-9)
    assertEquals(100.0, raised.last().low, 1e-9)
    assertEquals(100.5, raised.first().close, 1e-9)

    val lowered = PositionChartMath.mergeLivePriceIntoCandles(base, markPrice = 98.5)
    assertEquals(98.5, lowered.last().close, 1e-9)
    assertEquals(98.5, lowered.last().low, 1e-9)
    assertEquals(102.0, lowered.last().high, 1e-9)

    val outlier = PositionChartMath.mergeLivePriceIntoCandles(base, markPrice = 250.0)
    assertEquals(base, outlier)

    assertTrue(PositionChartMath.mergeLivePriceIntoCandles(emptyList(), 100.0).isEmpty())
  }

  @Test
  fun computeViewport_autoModeFlagsDistantTpAndSlWithoutSquashingCandles() {
    val candles =
      listOf(
        CandlePoint(1_000L, 99.8, 100.6, 99.4, 100.2),
        CandlePoint(2_000L, 100.2, 101.2, 100.0, 101.0),
      )
    val pos = samplePos(entry = 100.0, mark = 101.0, sl = 80.0, tp = 140.0, be = 100.1)

    val autoVp =
      PositionChartMath.computeViewport(
        candles = candles,
        position = pos,
        markPrice = 101.0,
        fitAllLevels = false,
      )
    assertTrue(autoVp.hasOffScreenSl)
    assertTrue(autoVp.hasOffScreenTp)
    assertTrue(autoVp.maxPrice < 110.0)
    assertTrue(autoVp.minPrice > 95.0)
    assertTrue(autoVp.gridTicks.isNotEmpty())

    val fullVp =
      PositionChartMath.computeViewport(
        candles = candles,
        position = pos,
        markPrice = 101.0,
        fitAllLevels = true,
      )
    assertFalse(fullVp.hasOffScreenSl)
    assertFalse(fullVp.hasOffScreenTp)
    assertTrue(fullVp.minPrice < 80.0)
    assertTrue(fullVp.maxPrice > 140.0)
  }

  @Test
  fun computeViewport_autoModeIncludesNearbySlAndTp() {
    val candles =
      listOf(
        CandlePoint(1_000L, 99.0, 101.5, 98.5, 100.5),
        CandlePoint(2_000L, 100.5, 102.0, 99.8, 101.2),
      )
    val pos = samplePos(entry = 100.0, mark = 101.2, sl = 97.5, tp = 104.5, be = 100.12)

    val vp =
      PositionChartMath.computeViewport(
        candles = candles,
        position = pos,
        markPrice = 101.2,
        fitAllLevels = false,
      )
    assertFalse(vp.hasOffScreenSl)
    assertFalse(vp.hasOffScreenTp)
    assertTrue(vp.minPrice < 97.5)
    assertTrue(vp.maxPrice > 104.5)
  }

  @Test
  fun findEntryCandleIndex_alignsCorrectlyAcrossWindow() {
    val step = ChartTimeframe.M5.intervalMillis
    val candles =
      List(5) { i ->
        CandlePoint(timestampMillis = 1_000_000L + i * step, open = 100.0, high = 101.0, low = 99.0, close = 100.5)
      }

    assertEquals(0, PositionChartMath.findEntryCandleIndex(candles, 0L, ChartTimeframe.M5))
    assertEquals(0, PositionChartMath.findEntryCandleIndex(candles, 500_000L, ChartTimeframe.M5))
    assertEquals(2, PositionChartMath.findEntryCandleIndex(candles, 1_000_000L + 2 * step + 10_000L, ChartTimeframe.M5))
    assertEquals(4, PositionChartMath.findEntryCandleIndex(candles, 1_000_000L + 10 * step, ChartTimeframe.M5))
  }

  @Test
  fun computeNiceTicks_returnsSortedTicksStrictlyInsideBounds() {
    val ticks = PositionChartMath.computeNiceTicks(minPrice = 94.3, maxPrice = 107.8, targetCount = 4)
    assertTrue(ticks.isNotEmpty())
    assertTrue(ticks.all { it > 94.3 && it < 107.8 })
    assertEquals(ticks.sorted(), ticks)
  }
}
