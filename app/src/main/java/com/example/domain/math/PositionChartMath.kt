package com.example.domain.math

import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.OpenPosition
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Computed vertical bounds and off-screen markers for the position candlestick chart.
 */
data class ChartViewport(
  val minPrice: Double,
  val maxPrice: Double,
  val gridTicks: List<Double>,
  val hasOffScreenSl: Boolean,
  val hasOffScreenTp: Boolean,
)

/**
 * Pure math helpers for aligning real exchange OHLC candlesticks with live Mark Price,
 * computing realistic auto-scaled viewports, and anchoring the trade entry position.
 */
object PositionChartMath {

  /**
   * Merges the latest real-time [markPrice] into the trailing candle so the forming candle
   * moves smoothly between periodic REST kline refreshes.
   */
  fun mergeLivePriceIntoCandles(
    candles: List<CandlePoint>,
    markPrice: Double,
  ): List<CandlePoint> {
    if (candles.isEmpty() || !markPrice.isFinite() || markPrice <= 0.0) return candles
    val last = candles.last()
    // Guard against wildly corrupt outliers (>45% single-tick jump from candle close)
    val ratio = abs(markPrice - last.close) / last.close.coerceAtLeast(1e-9)
    if (ratio > 0.45) return candles
    val updated =
      last.copy(
        high = maxOf(last.high, markPrice),
        low = minOf(last.low, markPrice),
        close = markPrice,
      )
    return candles.toMutableList().apply { this[lastIndex] = updated }
  }

  /**
   * Computes realistic Y-axis bounds.
   * When [fitAllLevels] is true ("Niveles" mode), SL, Entry, BE, and TP are all framed together.
   * When false ("Auto" mode), real candlestick price action drives the scale so candles never
   * flatten into a pancake if TP/SL sit very far away; Entry and Mark remain always visible,
   * and SL/TP are included when within a reasonable range (otherwise flagged as off-screen).
   */
  fun computeViewport(
    candles: List<CandlePoint>,
    position: OpenPosition,
    markPrice: Double,
    fitAllLevels: Boolean,
    targetTickCount: Int = 4,
  ): ChartViewport {
    val sl = position.stopLossPrice?.takeIf { it > 0.0 && it.isFinite() }
    val tp = position.takeProfitPrice?.takeIf { it > 0.0 && it.isFinite() }
    val be = position.breakEvenPrice?.takeIf { it > 0.0 && it.isFinite() }
    val entry = position.entryPrice

    var lo = Double.POSITIVE_INFINITY
    var hi = Double.NEGATIVE_INFINITY

    for (c in candles) {
      if (c.low < lo) lo = c.low
      if (c.high > hi) hi = c.high
    }

    // Always include Entry, Mark, and BE when present so the active trade anchor is visible
    lo = minOf(lo, entry, markPrice)
    hi = maxOf(hi, entry, markPrice)
    if (be != null) {
      lo = minOf(lo, be)
      hi = maxOf(hi, be)
    }

    val coreSpan = (hi - lo).takeIf { it > 1e-9 } ?: maxOf(markPrice * 0.004, 1e-6)
    val maxAutoLevelExpansion = coreSpan * 1.8

    var offSl = false
    var offTp = false

    if (fitAllLevels) {
      if (sl != null) {
        lo = minOf(lo, sl)
        hi = maxOf(hi, sl)
      }
      if (tp != null) {
        lo = minOf(lo, tp)
        hi = maxOf(hi, tp)
      }
    } else {
      if (sl != null) {
        val distOut =
          when {
            sl < lo -> lo - sl
            sl > hi -> sl - hi
            else -> 0.0
          }
        if (distOut <= maxAutoLevelExpansion) {
          lo = minOf(lo, sl)
          hi = maxOf(hi, sl)
        } else {
          offSl = true
        }
      }
      if (tp != null) {
        val distOut =
          when {
            tp < lo -> lo - tp
            tp > hi -> tp - hi
            else -> 0.0
          }
        if (distOut <= maxAutoLevelExpansion) {
          lo = minOf(lo, tp)
          hi = maxOf(hi, tp)
        } else {
          offTp = true
        }
      }
    }

    val rawSpan = (hi - lo).takeIf { it > 1e-9 } ?: maxOf(markPrice * 0.004, 1e-6)
    val padTop = rawSpan * 0.12
    val padBottom = rawSpan * 0.18 // extra breathing room for subtle bottom volume bars
    val minP = (lo - padBottom).coerceAtLeast(0.0)
    val maxP = hi + padTop

    val ticks = computeNiceTicks(minP, maxP, targetTickCount)
    // Check final visibility strictly against padded bounds
    val finalOffSl = sl != null && (sl < minP || sl > maxP)
    val finalOffTp = tp != null && (tp < minP || tp > maxP)

    return ChartViewport(
      minPrice = minP,
      maxPrice = maxP,
      gridTicks = ticks,
      hasOffScreenSl = offSl || finalOffSl,
      hasOffScreenTp = offTp || finalOffTp,
    )
  }

  /**
   * Finds the candle index where the position was opened so the TradingView-style Position Box
   * and entry marker dot anchor right on the actual entry candle.
   * Returns 0 if the position was opened before the visible candle window.
   */
  fun findEntryCandleIndex(
    candles: List<CandlePoint>,
    openedAtMillis: Long,
    timeframe: ChartTimeframe,
  ): Int {
    if (candles.isEmpty() || openedAtMillis <= 0L) return 0
    val firstTs = candles.first().timestampMillis
    if (openedAtMillis <= firstTs) return 0
    val lastIdx = candles.lastIndex
    for (i in candles.indices) {
      val openTs = candles[i].timestampMillis
      val closeTs = openTs + timeframe.intervalMillis
      if (openedAtMillis in openTs until closeTs) return i
      if (i < lastIdx && openedAtMillis < candles[i + 1].timestampMillis) return i
    }
    return lastIdx
  }

  fun computeNiceTicks(
    minPrice: Double,
    maxPrice: Double,
    targetCount: Int,
  ): List<Double> {
    val span = maxPrice - minPrice
    if (!span.isFinite() || span <= 1e-12 || targetCount < 2) return emptyList()
    val roughStep = span / (targetCount + 1).toDouble()
    val magnitude = 10.0.pow(floor(log10(roughStep)))
    val residual = roughStep / magnitude
    val niceResidual =
      when {
        residual <= 1.0 -> 1.0
        residual <= 2.0 -> 2.0
        residual <= 2.5 -> 2.5
        residual <= 5.0 -> 5.0
        else -> 10.0
      }
    val step = niceResidual * magnitude
    if (step <= 0.0 || !step.isFinite()) return emptyList()
    val start = ceil(minPrice / step) * step
    val ticks = mutableListOf<Double>()
    var v = start
    var guard = 0
    while (v < maxPrice && guard < 12) {
      if (v > minPrice) ticks.add(v)
      v += step
      guard++
    }
    return ticks
  }
}
