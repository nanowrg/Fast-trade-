package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.math.PositionAnalytics
import com.example.domain.math.PositionChartMath
import com.example.domain.math.PositionMetricsCalculator
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ExchangeId
import com.example.domain.model.OpenPosition
import com.example.domain.model.PositionPricePoint
import com.example.domain.model.TradeDirection
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class AxisLevelSpec(
  val id: String,
  val tag: String,
  val price: Double,
  val color: Color,
  val isSolidBackground: Boolean = false,
  val isPrimary: Boolean = false,
  val priority: Int = 1,
)

private data class PlacedAxisBadge(
  val spec: AxisLevelSpec,
  val rawY: Float,
  val labelY: Float,
)

private data class ChartScrubState(
  val price: Double,
  val xFraction: Float,
  val candleIndex: Int?,
)

/**
 * Exchange-grade interactive candlestick & position-level chart for an open futures position.
 * Displays real OHLC klines with volume histogram from Bitget/Bitunix, merged live Mark Price,
 * TradingView-style Risk/Reward box anchored at the opening candle, Entry/BE(PE)/SL/TP lines,
 * realistic Auto vs Full-Levels zoom, timeframe switcher, and interactive OHLC crosshair scrubbing.
 */
@Composable
fun PositionLevelChart(
  position: OpenPosition,
  candles: List<CandlePoint>,
  timeframe: ChartTimeframe,
  isLoadingCandles: Boolean,
  priceHistory: List<PositionPricePoint>,
  analytics: PositionAnalytics,
  beLabel: String,
  expanded: Boolean,
  onTimeframeSelected: (ChartTimeframe) -> Unit,
  modifier: Modifier = Modifier,
  customHeight: Dp? = null,
  onExpandFullscreen: (() -> Unit)? = null,
  isFullscreenMode: Boolean = false,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current

  var fitAllLevels by rememberSaveable(position.id) { mutableStateOf(false) }
  var visibleCandleCount by
    rememberSaveable(position.id, isFullscreenMode) {
      mutableIntStateOf(if (isFullscreenMode) 68 else if (expanded) 58 else 46)
    }
  var pinchFloatCount by remember(position.id, isFullscreenMode) { mutableFloatStateOf(visibleCandleCount.toFloat()) }

  val targetChartHeight =
    customHeight ?: if (expanded) 320.dp else 215.dp
  val chartHeight by
    animateDpAsState(
      targetValue = targetChartHeight,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "position_chart_height",
    )

  val markPrice = position.markPrice?.takeIf { it > 0.0 } ?: position.entryPrice
  val bePrice = position.breakEvenPrice?.takeIf { it > 0.0 }
  val slPrice = position.stopLossPrice?.takeIf { it > 0.0 }
  val tpPrice = position.takeProfitPrice?.takeIf { it > 0.0 }
  val liqPrice = position.liquidationPrice?.takeIf { it > 0.0 }

  val liveCandles =
    remember(candles, markPrice) {
      PositionChartMath.mergeLivePriceIntoCandles(candles, markPrice)
    }

  val isPastBe =
    if (bePrice != null) {
      when (position.direction) {
        TradeDirection.LONG -> markPrice >= bePrice
        TradeDirection.SHORT -> markPrice <= bePrice
      }
    } else {
      position.unrealizedPnl >= 0.0
    }
  val isNegative =
    when (position.direction) {
      TradeDirection.LONG -> markPrice < position.entryPrice
      TradeDirection.SHORT -> markPrice > position.entryPrice
    }

  val activeLineColor =
    when {
      isNegative -> tradingColors.shortAccent
      isPastBe -> tradingColors.longAccent
      else -> tradingColors.consoleInfo
    }

  val slColor =
    if (analytics.isSlProtected) tradingColors.longAccent else tradingColors.shortAccent
  val beColor =
    if (isPastBe || analytics.isSlAboveBe) tradingColors.longAccent else tradingColors.consoleInfo
  val entryColor = MaterialTheme.colorScheme.onSurface
  val tpColor = tradingColors.longAccent
  val liqColor = tradingColors.consoleWarn
  val bullColor = tradingColors.longAccent
  val bearColor = tradingColors.shortAccent

  // Build effective fallback series when candles haven't loaded yet
  val fallbackPrices =
    remember(priceHistory, markPrice, position.entryPrice) {
      val list = priceHistory.map { it.price }.filter { it > 0.0 && it.isFinite() }.toMutableList()
      if (list.isEmpty()) {
        list.add(position.entryPrice)
        list.add(markPrice)
      } else if (list.size == 1) {
        list.add(0, position.entryPrice)
        if (abs(list.last() - markPrice) > 1e-12) list.add(markPrice)
      } else if (abs(list.last() - markPrice) > 1e-12) {
        list.add(markPrice)
      }
      list
    }

  // Visible slice controlled by 2-finger pinch-to-zoom (16..100 candles)
  val effectiveCandleCount = visibleCandleCount.coerceIn(16, 100)
  val visibleCandles =
    remember(liveCandles, effectiveCandleCount) {
      if (liveCandles.size > effectiveCandleCount) liveCandles.takeLast(effectiveCandleCount)
      else liveCandles
    }

  // Viewport bounds with realistic Auto scaling vs full SL-TP framing
  val viewport =
    remember(visibleCandles, position.entryPrice, bePrice, slPrice, tpPrice, liqPrice, markPrice, fitAllLevels, expanded, isFullscreenMode) {
      val sourceCandles =
        if (visibleCandles.isNotEmpty()) visibleCandles
        else {
          fallbackPrices.mapIndexed { idx, p ->
            CandlePoint(timestampMillis = idx.toLong(), open = p, high = p, low = p, close = p)
          }
        }
      PositionChartMath.computeViewport(
        candles = sourceCandles,
        position = position,
        markPrice = markPrice,
        fitAllLevels = fitAllLevels,
        targetTickCount = if (isFullscreenMode) 7 else if (expanded) 5 else 4,
      )
    }

  val minPrice = viewport.minPrice
  val maxPrice = viewport.maxPrice

  // Levels strictly inside the visible plot (for horizontal lines + left tags)
  val levelLines =
    remember(position.entryPrice, bePrice, slPrice, tpPrice, liqPrice, beLabel, slColor, beColor, entryColor, tpColor, liqColor, analytics.isSlProtected, minPrice, maxPrice) {
      buildList {
        tpPrice?.takeIf { it in minPrice..maxPrice }?.let {
          add(AxisLevelSpec(id = "TP", tag = "TP", price = it, color = tpColor, priority = 2))
        }
        bePrice?.takeIf { it in minPrice..maxPrice }?.let {
          add(AxisLevelSpec(id = "BE", tag = beLabel, price = it, color = beColor, priority = 3))
        }
        add(
          AxisLevelSpec(
            id = "ENTRY",
            tag = "E",
            price = position.entryPrice,
            color = entryColor,
            priority = 2,
          )
        )
        slPrice?.takeIf { it in minPrice..maxPrice }?.let {
          add(
            AxisLevelSpec(
              id = "SL",
              tag = if (analytics.isSlProtected) "SL✓" else "SL",
              price = it,
              color = slColor,
              isPrimary = analytics.isSlProtected,
              priority = 2,
            )
          )
        }
        liqPrice?.takeIf { it in minPrice..maxPrice }?.let {
          add(
            AxisLevelSpec(
              id = "LIQ",
              tag = "LIQ",
              price = it,
              color = liqColor,
              priority = 4,
            )
          )
        }
      }
    }

  // Right-axis badges include the live solid Mark Price pill on top of level lines
  val axisSpecs =
    remember(levelLines, markPrice, activeLineColor) {
      levelLines +
        AxisLevelSpec(
          id = "MARK",
          tag = "M",
          price = markPrice,
          color = activeLineColor,
          isSolidBackground = true,
          isPrimary = true,
          priority = 0,
        )
    }

  val entryCandleIdx =
    remember(visibleCandles, position.openedAtMillis, timeframe) {
      PositionChartMath.findEntryCandleIndex(
        candles = visibleCandles,
        openedAtMillis = position.openedAtMillis,
        timeframe = timeframe,
      )
    }

  var plotSize by remember { mutableStateOf(IntSize.Zero) }
  var scrubState by remember(position.id) { mutableStateOf<ChartScrubState?>(null) }
  var lastCrossedId by remember(position.id) { mutableStateOf<String?>(null) }

  val latestMin by rememberUpdatedState(minPrice)
  val latestMax by rememberUpdatedState(maxPrice)
  val latestLevels by rememberUpdatedState(levelLines)
  val latestCandles by rememberUpdatedState(visibleCandles)
  val latestMaxCandles by rememberUpdatedState(liveCandles.size.coerceAtLeast(32).coerceAtMost(100))

  val timeAxisHeightDp = if (visibleCandles.size >= 4) 19.dp else 0.dp
  val padTopPx = with(density) { 12.dp.toPx() }
  val padBottomPx = with(density) { (if (expanded || isFullscreenMode) 12.dp else 10.dp).toPx() }
  val plotRightMarginPx = with(density) { 14.dp.toPx() }
  val plotLeftMarginPx = with(density) { 6.dp.toPx() }
  val minBadgeGapPx = with(density) { 18.dp.toPx() }

  fun yForPrice(price: Double, plotH: Float): Float {
    val usableH = (plotH - padTopPx - padBottomPx).coerceAtLeast(1f)
    val span = (maxPrice - minPrice).coerceAtLeast(1e-9)
    val norm = ((price - minPrice) / span).toFloat().coerceIn(0f, 1f)
    return padTopPx + (1f - norm) * usableH
  }

  fun priceForY(y: Float, plotH: Float, minP: Double, maxP: Double): Double {
    val usableH = (plotH - padTopPx - padBottomPx).coerceAtLeast(1f)
    val normFromTop = ((y - padTopPx) / usableH).coerceIn(0f, 1f)
    return maxP - normFromTop.toDouble() * (maxP - minP)
  }

  fun candleIndexForX(x: Float, plotW: Float, candlesCount: Int): Int? {
    if (candlesCount <= 0) return null
    val usableW = (plotW - plotLeftMarginPx - plotRightMarginPx).coerceAtLeast(1f)
    val stepX = usableW / candlesCount.toFloat()
    val raw = ((x - plotLeftMarginPx) / stepX).toInt()
    return raw.coerceIn(0, candlesCount - 1)
  }

  val plotAreaHeightPx = (plotSize.height - with(density) { timeAxisHeightDp.toPx() }).coerceAtLeast(0f)

  val placedBadges =
    remember(axisSpecs, minPrice, maxPrice, plotAreaHeightPx, minBadgeGapPx) {
      if (plotAreaHeightPx <= 1f) emptyList()
      else {
        val sorted =
          axisSpecs
            .map { spec -> spec to yForPrice(spec.price, plotAreaHeightPx) }
            .sortedBy { it.second }
        val ys = sorted.map { it.second }.toMutableList()
        for (i in 1 until ys.size) {
          if (ys[i] - ys[i - 1] < minBadgeGapPx) {
            ys[i] = ys[i - 1] + minBadgeGapPx
          }
        }
        val maxY = (plotAreaHeightPx - with(density) { 8.dp.toPx() }).coerceAtLeast(with(density) { 8.dp.toPx() })
        val minY = with(density) { 8.dp.toPx() }
        if (ys.isNotEmpty() && ys.last() > maxY) {
          ys[ys.lastIndex] = maxY
          for (i in ys.lastIndex - 1 downTo 0) {
            if (ys[i + 1] - ys[i] < minBadgeGapPx) {
              ys[i] = ys[i + 1] - minBadgeGapPx
            }
          }
        }
        if (ys.isNotEmpty() && ys.first() < minY) {
          ys[0] = minY
          for (i in 1 until ys.size) {
            if (ys[i] - ys[i - 1] < minBadgeGapPx) {
              ys[i] = ys[i - 1] + minBadgeGapPx
            }
          }
        }
        sorted.mapIndexed { idx, (spec, rawY) ->
          PlacedAxisBadge(spec = spec, rawY = rawY, labelY = ys[idx].coerceIn(minY, maxY))
        }
      }
    }

  val labelGutterWidth = 92.dp
  val timeFormatter =
    remember(timeframe) {
      SimpleDateFormat(if (timeframe == ChartTimeframe.H1) "dd/MM HH:mm" else "HH:mm", Locale.US)
    }
  val shortTimeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }

  val chartBgTop = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
  val chartBgBottom = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
  val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)

  Column(
    modifier = modifier.fillMaxWidth().testTag("position_level_chart_${position.symbol}"),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    // Slim top control bar: Timeframes + Auto/Niveles scale toggle + Expandir fullscreen button
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ChartTimeframe.entries.forEach { tf ->
          val selected = tf == timeframe
          val bg =
            if (selected) tradingColors.longAccent.copy(alpha = 0.20f)
            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.42f)
          val fg =
            if (selected) tradingColors.longAccent
            else MaterialTheme.colorScheme.onSurfaceVariant
          val strokeColor =
            if (selected) tradingColors.longAccent.copy(alpha = 0.58f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(bg)
                .border(0.9.dp, strokeColor, CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTimeframeSelected(tf)
                }
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("chart_tf_${tf.label}_${position.symbol}"),
          ) {
            Text(
              text = tf.label,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = fg,
              maxLines = 1,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val hasLevelsToZoom = slPrice != null || tpPrice != null
        if (hasLevelsToZoom) {
          val zoomBg =
            if (fitAllLevels) tradingColors.consoleInfo.copy(alpha = 0.18f)
            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.52f)
          val zoomFg =
            if (fitAllLevels) tradingColors.consoleInfo
            else MaterialTheme.colorScheme.onSurfaceVariant
          val zoomBorder =
            if (fitAllLevels) tradingColors.consoleInfo.copy(alpha = 0.52f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(zoomBg)
                .border(0.9.dp, zoomBorder, CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  fitAllLevels = !fitAllLevels
                }
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("chart_scale_toggle_${position.symbol}"),
          ) {
            Text(
              text = if (fitAllLevels) "Niveles" else "Auto",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              color = zoomFg,
              maxLines = 1,
            )
          }
        }

        if (onExpandFullscreen != null) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f))
                .border(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onExpandFullscreen()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag("chart_expand_fullscreen_${position.symbol}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.OpenInFull,
              contentDescription = "Ampliar gráfico",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    }

    // Main chart container
    val chartBgBrush =
      remember(chartBgTop, chartBgBottom) {
        Brush.verticalGradient(listOf(chartBgTop, chartBgBottom))
      }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(chartHeight)
          .clip(RoundedCornerShape(16.dp))
          .background(chartBgBrush)
          .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        // Left interactive Canvas plot area + always-visible bottom time axis
        Column(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .onSizeChanged { plotSize = it },
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .weight(1f)
                .pointerInput(position.id) {
                  // 2-finger pinch-to-zoom without interfering with 1-finger OHLC scrub
                  awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinchActive = false
                    do {
                      val event = awaitPointerEvent()
                      val pressedCount = event.changes.count { it.pressed }
                      if (pressedCount >= 2) {
                        val zoom = event.calculateZoom()
                        if (abs(zoom - 1f) > 0.01f) {
                          if (!pinchActive) {
                            pinchActive = true
                            scrubState = null
                            lastCrossedId = null
                            pinchFloatCount = visibleCandleCount.toFloat()
                          }
                          val nextFloat = (pinchFloatCount / zoom).coerceIn(16f, latestMaxCandles.toFloat())
                          pinchFloatCount = nextFloat
                          val nextInt = nextFloat.roundToInt().coerceIn(16, latestMaxCandles)
                          if (nextInt != visibleCandleCount) {
                            visibleCandleCount = nextInt
                          }
                          event.changes.forEach { it.consume() }
                        }
                      }
                    } while (event.changes.any { it.pressed })
                  }
                }
                .pointerInput(position.id) {
                  detectTapGestures(
                    onTap = { offset ->
                      val h = size.height.toFloat()
                      val w = size.width.toFloat().coerceAtLeast(1f)
                      if (scrubState != null) {
                        scrubState = null
                        lastCrossedId = null
                      } else {
                        val p = priceForY(offset.y, h, latestMin, latestMax)
                        val cIdx = candleIndexForX(offset.x, w, latestCandles.size)
                        scrubState =
                          ChartScrubState(
                            price = p,
                            xFraction = (offset.x / w).coerceIn(0f, 1f),
                            candleIndex = cIdx,
                          )
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                    }
                  )
                }
                .pointerInput(position.id) {
                  detectDragGestures(
                    onDragStart = { offset ->
                      val h = size.height.toFloat()
                      val w = size.width.toFloat().coerceAtLeast(1f)
                      val p = priceForY(offset.y, h, latestMin, latestMax)
                      val cIdx = candleIndexForX(offset.x, w, latestCandles.size)
                      scrubState =
                        ChartScrubState(
                          price = p,
                          xFraction = (offset.x / w).coerceIn(0f, 1f),
                          candleIndex = cIdx,
                        )
                    },
                    onDrag = { change, _ ->
                      change.consume()
                      val h = size.height.toFloat()
                      val w = size.width.toFloat().coerceAtLeast(1f)
                      val p = priceForY(change.position.y, h, latestMin, latestMax)
                      val xf = (change.position.x / w).coerceIn(0f, 1f)
                      val cIdx = candleIndexForX(change.position.x, w, latestCandles.size)
                      scrubState = ChartScrubState(price = p, xFraction = xf, candleIndex = cIdx)

                      val threshold = (latestMax - latestMin) * 0.025
                      val nearestId =
                        latestLevels
                          .minByOrNull { abs(it.price - p) }
                          ?.takeIf { abs(it.price - p) <= threshold }
                          ?.id
                      if (nearestId != null && nearestId != lastCrossedId) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastCrossedId = nearestId
                      } else if (nearestId == null) {
                        lastCrossedId = null
                      }
                    },
                    onDragEnd = {
                      scrubState = null
                      lastCrossedId = null
                    },
                    onDragCancel = {
                      scrubState = null
                      lastCrossedId = null
                    },
                  )
                }
                .testTag("position_chart_canvas_${position.symbol}"),
          ) {
            val surfaceBg = MaterialTheme.colorScheme.surface
            val dashLevelEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) }
            val dashGridEffect = remember { PathEffect.dashPathEffect(floatArrayOf(3f, 6f)) }
            val fineDash = remember { PathEffect.dashPathEffect(floatArrayOf(5f, 4f)) }
            val strokePath = remember { Path() }
            val fillPath = remember { Path() }
            val diamondPath = remember { Path() }
            val fallbackPts = remember { ArrayList<Offset>() }
            val maxVol =
              remember(visibleCandles) {
                visibleCandles.maxOfOrNull { it.volume }?.takeIf { it > 0.0 } ?: 0.0
              }
            val profitBandColors =
              remember(position.direction, tradingColors.longAccent) {
                if (position.direction == TradeDirection.LONG) {
                  listOf(
                    tradingColors.longAccent.copy(alpha = 0.09f),
                    tradingColors.longAccent.copy(alpha = 0.015f),
                  )
                } else {
                  listOf(
                    tradingColors.longAccent.copy(alpha = 0.015f),
                    tradingColors.longAccent.copy(alpha = 0.09f),
                  )
                }
              }

            Canvas(modifier = Modifier.fillMaxSize()) {
              val w = size.width
              val h = size.height
              val usableW = (w - plotLeftMarginPx - plotRightMarginPx).coerceAtLeast(1f)
              val count = visibleCandles.size
              val stepX = if (count > 0) usableW / count.toFloat() else usableW

              fun candleCenterX(idx: Int): Float =
                plotLeftMarginPx + (idx + 0.5f) * stepX

              // 1. Subtle horizontal gridlines aligned with rounded price ticks
              for (tick in viewport.gridTicks) {
                val gy = yForPrice(tick, h)
                if (gy in 2f..(h - 2f)) {
                  drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 0.7.dp.toPx(),
                    pathEffect = dashGridEffect,
                  )
                }
              }

              // Subtle vertical time gridlines
              if (count >= 8) {
                val vStep = (count / 4).coerceAtLeast(1)
                var i = vStep
                while (i < count) {
                  val vx = candleCenterX(i)
                  drawLine(
                    color = gridColor.copy(alpha = 0.55f),
                    start = Offset(vx, 0f),
                    end = Offset(vx, h),
                    strokeWidth = 0.6.dp.toPx(),
                  )
                  i += vStep
                }
              }

              // 2. TradingView-style Position Risk/Reward Box anchored from the entry candle
              val entryY = yForPrice(position.entryPrice, h)
              val beY = bePrice?.let { yForPrice(it, h) }
              val slY = slPrice?.let { yForPrice(it, h) }
              val tpY = tpPrice?.let { yForPrice(it, h) }
              val markY = yForPrice(markPrice, h)

              val boxStartX =
                if (count > 0) (candleCenterX(entryCandleIdx) - stepX * 0.25f).coerceAtLeast(0f)
                else 0f
              val boxWidth = (w - boxStartX).coerceAtLeast(0f)

              // Profit region (towards TP if defined, else towards visible profit edge)
              val profitAnchorY = beY ?: entryY
              val profitEdgeY =
                if (tpY != null && tpPrice in minPrice..maxPrice) tpY
                else if (position.direction == TradeDirection.LONG) 0f
                else h
              val pTop = minOf(profitAnchorY, profitEdgeY)
              val pHeight = abs(profitEdgeY - profitAnchorY)
              if (pHeight > 1f && boxWidth > 1f) {
                drawRect(
                  brush =
                    Brush.verticalGradient(
                      colors = profitBandColors,
                      startY = pTop,
                      endY = pTop + pHeight,
                    ),
                  topLeft = Offset(boxStartX, pTop),
                  size = Size(boxWidth, pHeight),
                )
              }

              // Fee / Break-Even band between Entry and BE/PE
              if (beY != null && boxWidth > 1f) {
                val topB = minOf(entryY, beY)
                val heightB = abs(beY - entryY)
                if (heightB > 1f) {
                  drawRect(
                    color = tradingColors.consoleInfo.copy(alpha = 0.11f),
                    topLeft = Offset(boxStartX, topB),
                    size = Size(boxWidth, heightB),
                  )
                }
              }

              // Risk region between Entry and SL (green when SL is protected!)
              if (slY != null && boxWidth > 1f) {
                val topS = minOf(entryY, slY)
                val heightS = abs(slY - entryY)
                if (heightS > 1f) {
                  val bandColor =
                    if (analytics.isSlProtected) tradingColors.longAccent
                    else tradingColors.shortAccent
                  drawRect(
                    color = bandColor.copy(alpha = if (analytics.isSlProtected) 0.13f else 0.12f),
                    topLeft = Offset(boxStartX, topS),
                    size = Size(boxWidth, heightS),
                  )
                }
              }

              // 3. Real OHLC candlesticks + rounded bottom volume histogram
              if (count > 0) {
                val volMaxHeight = h * 0.18f
                val bodyWidth = (stepX * 0.72f).coerceIn(2.5.dp.toPx(), 12.dp.toPx())
                val wickWidth = 1.2.dp.toPx().coerceAtMost(bodyWidth * 0.4f)
                val minBodyH = 1.6.dp.toPx()

                for (i in visibleCandles.indices) {
                  val c = visibleCandles[i]
                  val cx = candleCenterX(i)
                  val cColor = if (c.isBullish) bullColor else bearColor

                  // Volume bar anchored at bottom with softly rounded top
                  if (maxVol > 0.0 && c.volume > 0.0) {
                    val vNorm = (c.volume / maxVol).toFloat().coerceIn(0f, 1f)
                    val vH = (vNorm * volMaxHeight).coerceAtLeast(1.5.dp.toPx())
                    drawRoundRect(
                      color = cColor.copy(alpha = 0.26f),
                      topLeft = Offset(cx - bodyWidth / 2f, h - vH),
                      size = Size(bodyWidth, vH),
                      cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
                    )
                  }

                  // Wick (High -> Low)
                  val highY = yForPrice(c.high, h)
                  val lowY = yForPrice(c.low, h)
                  drawLine(
                    color = cColor.copy(alpha = 0.94f),
                    start = Offset(cx, highY),
                    end = Offset(cx, lowY),
                    strokeWidth = wickWidth,
                    cap = StrokeCap.Round,
                  )

                  // Body (Open -> Close)
                  val openY = yForPrice(c.open, h)
                  val closeY = yForPrice(c.close, h)
                  val rawTop = minOf(openY, closeY)
                  val rawH = abs(closeY - openY)
                  val finalH = rawH.coerceAtLeast(minBodyH)
                  val finalTop = if (rawH < minBodyH) rawTop - (minBodyH - rawH) / 2f else rawTop

                  drawRoundRect(
                    color = cColor,
                    topLeft = Offset(cx - bodyWidth / 2f, finalTop),
                    size = Size(bodyWidth, finalH),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
                  )
                }
              } else {
                // Smooth live fallback trajectory while candles load or offline
                val pCount = fallbackPrices.size
                fallbackPts.clear()
                for (i in 0 until pCount) {
                  val x =
                    if (pCount <= 1) plotLeftMarginPx + usableW
                    else plotLeftMarginPx + (i.toFloat() / (pCount - 1).toFloat()) * usableW
                  fallbackPts.add(Offset(x, yForPrice(fallbackPrices[i], h)))
                }
                if (fallbackPts.size >= 2) {
                  strokePath.reset()
                  fillPath.reset()
                  strokePath.moveTo(fallbackPts[0].x, fallbackPts[0].y)
                  fillPath.moveTo(fallbackPts[0].x, entryY)
                  fillPath.lineTo(fallbackPts[0].x, fallbackPts[0].y)
                  for (i in 0 until fallbackPts.lastIndex) {
                    val p0 = fallbackPts[i]
                    val p1 = fallbackPts[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    strokePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                  }
                  val lastPt = fallbackPts.last()
                  fillPath.lineTo(lastPt.x, entryY)
                  fillPath.close()
                  drawPath(path = fillPath, color = activeLineColor.copy(alpha = 0.14f))
                  drawPath(
                    path = strokePath,
                    color = activeLineColor,
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                  )
                }
              }

              // 4. Horizontal dashed reference lines (TP, BE/PE, Entry, SL, LIQ)
              for (lv in levelLines) {
                val y = yForPrice(lv.price, h)
                drawLine(
                  color = lv.color.copy(alpha = if (lv.id == "ENTRY") 0.72f else 0.85f),
                  start = Offset(0f, y),
                  end = Offset(w, y),
                  strokeWidth = if (lv.isPrimary) 1.5.dp.toPx() else 1.1.dp.toPx(),
                  pathEffect = if (lv.id == "SL" && analytics.isSlProtected) null else dashLevelEffect,
                )
              }

              // Subtle vertical dashed line + glowing hollow Entry circle marker on the opening candle
              if (count > 0) {
                val ex = candleCenterX(entryCandleIdx)
                val entryDotColor = if (position.direction == TradeDirection.LONG) bullColor else bearColor
                drawLine(
                  color = entryColor.copy(alpha = 0.22f),
                  start = Offset(ex, 0f),
                  end = Offset(ex, h),
                  strokeWidth = 0.9.dp.toPx(),
                  pathEffect = fineDash,
                )
                drawCircle(
                  color = entryDotColor.copy(alpha = 0.28f),
                  radius = 8.5.dp.toPx(),
                  center = Offset(ex, entryY),
                )
                drawCircle(
                  color = surfaceBg,
                  radius = 4.8.dp.toPx(),
                  center = Offset(ex, entryY),
                )
                drawCircle(
                  color = entryDotColor,
                  radius = 4.8.dp.toPx(),
                  center = Offset(ex, entryY),
                  style = Stroke(width = 2.dp.toPx()),
                )
              }

              // 5. Live Mark Price hairline & glowing node at the right forming candle
              drawLine(
                color = activeLineColor.copy(alpha = 0.78f),
                start = Offset(0f, markY),
                end = Offset(w, markY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = fineDash,
              )
              val liveNodeX = if (count > 0) candleCenterX(count - 1) else (w - plotRightMarginPx)
              drawCircle(
                color = activeLineColor.copy(alpha = 0.30f),
                radius = 6.5.dp.toPx(),
                center = Offset(liveNodeX, markY),
              )
              drawCircle(
                color = surfaceBg,
                radius = 3.4.dp.toPx(),
                center = Offset(liveNodeX, markY),
              )
              drawCircle(
                color = activeLineColor,
                radius = 2.2.dp.toPx(),
                center = Offset(liveNodeX, markY),
              )

              // 6. Interactive crosshair scrub
              val activeScrub = scrubState
              if (activeScrub != null) {
                val sy = yForPrice(activeScrub.price, h)
                val sx =
                  activeScrub.candleIndex
                    ?.takeIf { count > 0 }
                    ?.let { candleCenterX(it) }
                    ?: (activeScrub.xFraction * w).coerceIn(plotLeftMarginPx, w - plotRightMarginPx)
                val estPnl = PositionMetricsCalculator.estimatePnlAtPrice(position, activeScrub.price)
                val scrubColor =
                  if (estPnl >= 0.0) tradingColors.longAccent else tradingColors.shortAccent

                drawLine(
                  color = scrubColor.copy(alpha = 0.85f),
                  start = Offset(0f, sy),
                  end = Offset(w, sy),
                  strokeWidth = 1.1.dp.toPx(),
                  pathEffect = fineDash,
                )
                drawLine(
                  color = entryColor.copy(alpha = 0.35f),
                  start = Offset(sx, 0f),
                  end = Offset(sx, h),
                  strokeWidth = 0.9.dp.toPx(),
                  pathEffect = fineDash,
                )
                drawCircle(
                  color = scrubColor.copy(alpha = 0.24f),
                  radius = 6.dp.toPx(),
                  center = Offset(sx, sy),
                )
                drawCircle(
                  color = scrubColor,
                  radius = 3.dp.toPx(),
                  center = Offset(sx, sy),
                )
              }
            }

            // Left-side subtle inline tags for visible reference levels
            val halfTagPx = with(density) { 6.5.dp.toPx() }
            if (plotAreaHeightPx > 1f) {
              for (lv in levelLines) {
                val ly = yForPrice(lv.price, plotAreaHeightPx)
                val yOffset = (ly - halfTagPx).roundToInt().coerceIn(2, (plotAreaHeightPx - 14f).roundToInt().coerceAtLeast(2))
                Surface(
                  color = surfaceBg.copy(alpha = 0.80f),
                  shape = RoundedCornerShape(4.dp),
                  modifier =
                    Modifier.align(Alignment.TopStart)
                      .padding(start = 4.dp)
                      .offset { IntOffset(x = 0, y = yOffset) },
                ) {
                  Text(
                    text = lv.tag,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = lv.color,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                  )
                }
              }
            }

            // Off-screen TP/SL directional indicator pills when Auto zoom hides a distant level
            if (!fitAllLevels) {
              if (viewport.hasOffScreenTp && tpPrice != null) {
                val isAbove = tpPrice > maxPrice
                OffScreenLevelBadge(
                  text = "${if (isAbove) "▲" else "▼"} TP ${QuickTradeCalculator.formatPrice(tpPrice, position.pricePlace)}",
                  color = tpColor,
                  onClick = { fitAllLevels = true },
                  modifier =
                    Modifier.align(if (isAbove) Alignment.TopEnd else Alignment.BottomEnd)
                      .padding(horizontal = 5.dp, vertical = 4.dp),
                )
              }
              if (viewport.hasOffScreenSl && slPrice != null) {
                val isAbove = slPrice > maxPrice
                OffScreenLevelBadge(
                  text = "${if (isAbove) "▲" else "▼"} SL ${QuickTradeCalculator.formatPrice(slPrice, position.pricePlace)}",
                  color = slColor,
                  onClick = { fitAllLevels = true },
                  modifier =
                    Modifier.align(if (isAbove) Alignment.TopEnd else Alignment.BottomEnd)
                      .padding(
                        end = 5.dp,
                        top = if (isAbove && viewport.hasOffScreenTp) 24.dp else 4.dp,
                        bottom = if (!isAbove && viewport.hasOffScreenTp) 24.dp else 4.dp,
                      ),
                )
              }
            }

            // Loading indicator overlay while fetching initial klines
            if (isLoadingCandles && visibleCandles.isEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "Velas ${timeframe.label}...",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            // Interactive scrub readout pill (Price, PnL, %, R, plus OHLC when expanded)
            val activeScrub = scrubState
            if (activeScrub != null) {
              val estPnl = PositionMetricsCalculator.estimatePnlAtPrice(position, activeScrub.price)
              val movePct = PositionMetricsCalculator.signedMovePct(position, activeScrub.price)
              val oneR = analytics.signedPnlAtSlUsdt?.takeIf { it < -0.0001 }?.let { abs(it) }
              val rText =
                oneR?.let { r ->
                  val valR = estPnl / r
                  val rSign = if (valR >= 0.0) "+" else ""
                  " · $rSign${String.format(Locale.US, "%.2f", valR)}R"
                }.orEmpty()
              val pnlSign = if (estPnl >= 0.0) "+" else "-"
              val pctSign = if (movePct >= 0.0) "+" else ""
              val scrubColor =
                if (estPnl >= 0.0) tradingColors.longAccent else tradingColors.shortAccent
              val candle = activeScrub.candleIndex?.let { visibleCandles.getOrNull(it) }

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                shape = RoundedCornerShape(10.dp),
                modifier =
                  Modifier.align(Alignment.TopStart)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .border(1.dp, scrubColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .testTag("position_chart_scrub_readout"),
              ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
                  Text(
                    text =
                      "${QuickTradeCalculator.formatPrice(activeScrub.price, position.pricePlace)} · $pnlSign$${QuickTradeCalculator.formatUsdt(abs(estPnl))} ($pctSign${String.format(Locale.US, "%.2f", movePct)}%$rText)",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = scrubColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (candle != null) {
                    val cTime = timeFormatter.format(Date(candle.timestampMillis))
                    val pFmt = { p: Double -> QuickTradeCalculator.formatPrice(p, position.pricePlace) }
                    Text(
                      text = "$cTime  O ${pFmt(candle.open)}  H ${pFmt(candle.high)}  L ${pFmt(candle.low)}  C ${pFmt(candle.close)}",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 7.5.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          // Real X-axis timestamps always visible whenever candles exist
          if (visibleCandles.size >= 4) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .height(timeAxisHeightDp)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                  .padding(horizontal = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val idxs = listOf(0, visibleCandles.size / 3, (visibleCandles.size * 2) / 3, visibleCandles.lastIndex)
              idxs.distinct().forEach { idx ->
                val ts = visibleCandles[idx].timestampMillis
                Text(
                  text = shortTimeFormatter.format(Date(ts)),
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 8.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                  maxLines = 1,
                )
              }
            }
          }
        }

        // Crisp vertical divider separating plot from right price axis
        Box(
          modifier =
            Modifier.width(1.dp)
              .fillMaxHeight()
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
        )

        // Right Y-axis gutter with subtle tick labels + collision-free level & live Mark badges
        Box(
          modifier =
            Modifier.width(labelGutterWidth)
              .fillMaxHeight()
              .padding(bottom = timeAxisHeightDp, start = 3.dp, end = 3.dp),
        ) {
          // Subtle muted background price ticks (only when far from colored badges)
          if (plotAreaHeightPx > 1f) {
            val tickHalfPx = with(density) { 5.dp.toPx() }
            for (tick in viewport.gridTicks) {
              val ty = yForPrice(tick, plotAreaHeightPx)
              val collides = placedBadges.any { abs(it.labelY - ty) < minBadgeGapPx * 0.9f }
              if (!collides && ty > 6f && ty < plotAreaHeightPx - 8f) {
                Text(
                  text = QuickTradeCalculator.formatPrice(tick, position.pricePlace),
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 7.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
                  maxLines = 1,
                  modifier =
                    Modifier.align(Alignment.TopEnd)
                      .padding(end = 3.dp)
                      .offset { IntOffset(x = 0, y = (ty - tickHalfPx).roundToInt().coerceAtLeast(0)) },
                )
              }
            }
          }

          // Colored level & solid live Mark price pills
          val halfPillPx = with(density) { 8.dp.toPx() }
          for (placed in placedBadges) {
            val topOffsetPx = (placed.labelY - halfPillPx).roundToInt().coerceAtLeast(0)
            val isSolid = placed.spec.isSolidBackground
            val pillBg =
              if (isSolid) placed.spec.color
              else placed.spec.color.copy(alpha = if (placed.spec.id == "ENTRY") 0.14f else 0.18f)
            val pillBorder =
              if (isSolid) Color.Transparent
              else placed.spec.color.copy(alpha = 0.48f)
            val textColor =
              if (isSolid) {
                if (placed.spec.color.luminance() > 0.45f) Color(0xFF061E0B) else Color.White
              } else {
                placed.spec.color
              }

            Surface(
              color = pillBg,
              shape = RoundedCornerShape(5.dp),
              border = if (isSolid) null else BorderStroke(0.75.dp, pillBorder),
              modifier =
                Modifier.fillMaxWidth()
                  .offset { IntOffset(x = 0, y = topOffsetPx) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = placed.spec.tag,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = if (isFullscreenMode) 8.sp else 7.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                  maxLines = 1,
                )
                Text(
                  text = QuickTradeCalculator.formatPrice(placed.spec.price, position.pricePlace),
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = if (isFullscreenMode) 8.8.sp else 8.2.sp,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Minimal footer under chart
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val statusColor =
        when {
          analytics.isSlProtected -> tradingColors.longAccent
          isNegative -> tradingColors.shortAccent
          isPastBe -> tradingColors.longAccent
          else -> tradingColors.consoleInfo
        }
      val statusText =
        when {
          analytics.isSlProtected && analytics.isSlAboveBe -> "SL protegido sobre $beLabel ✓"
          analytics.isSlProtected -> "SL protegido en Entry ✓"
          isNegative && slPrice != null -> {
            val slDist = abs(position.entryPrice - slPrice).coerceAtLeast(1e-9)
            val pctToSl =
              ((abs(markPrice - position.entryPrice) / slDist) * 100.0).coerceIn(0.0, 100.0)
            "-${String.format(Locale.US, "%.0f", pctToSl)}% hacia SL"
          }
          isNegative -> "Bajo Entry"
          isPastBe -> "Sobre $beLabel ✓"
          else -> "Hacia $beLabel"
        }

      Text(
        text = statusText,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        color = statusColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text =
          when {
            scrubState != null -> "Suelta para volver en vivo"
            visibleCandles.isNotEmpty() ->
              if (isFullscreenMode) "Velas ${timeframe.label} · pellizca zoom · desliza OHLC"
              else "Velas ${timeframe.label} · desliza OHLC"
            else -> "Mark ${QuickTradeCalculator.formatPrice(markPrice, position.pricePlace)} · en vivo"
          },
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

/**
 * Full-screen frosted-glass candlestick modal for deep inspection of an open position.
 * Adapts chart height cleanly with BoxWithConstraints and preserves 2-finger pinch zoom & OHLC scrub.
 */
@Composable
fun FullscreenPositionChartDialog(
  exchange: ExchangeId,
  position: OpenPosition,
  candles: List<CandlePoint>,
  timeframe: ChartTimeframe,
  isLoadingCandles: Boolean,
  priceHistory: List<PositionPricePoint>,
  analytics: PositionAnalytics,
  beLabel: String,
  isClosing: Boolean,
  onTimeframeSelected: (ChartTimeframe) -> Unit,
  onRequestClosePosition: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val isLong = position.direction == TradeDirection.LONG
  val dirColor = if (isLong) tradingColors.longAccent else tradingColors.shortAccent
  val isPnlPos = position.unrealizedPnl >= 0.0
  val pnlColor = if (isPnlPos) tradingColors.longAccent else tradingColors.shortAccent
  val pnlPrefix = if (isPnlPos) "+" else "-"
  val roeStr =
    position.roePct?.let { roe ->
      val sign = if (roe >= 0.0) "+" else ""
      " ($sign${String.format(Locale.US, "%.2f", roe)}%)"
    } ?: ""

  val qtyStr =
    BigDecimal.valueOf(position.size)
      .setScale(position.volumePlace.coerceIn(0, 8), RoundingMode.DOWN)
      .stripTrailingZeros()
      .toPlainString()
  val entryStr = QuickTradeCalculator.formatPrice(position.entryPrice, position.pricePlace)
  val beStr =
    position.breakEvenPrice?.let { QuickTradeCalculator.formatPrice(it, position.pricePlace) } ?: "--"
  val slStr =
    position.stopLossPrice?.let { QuickTradeCalculator.formatPrice(it, position.pricePlace) } ?: "--"
  val liqStr =
    position.liquidationPrice?.let { QuickTradeCalculator.formatPrice(it, position.pricePlace) } ?: "--"

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.72f))
          .padding(horizontal = 10.dp, vertical = 18.dp),
      contentAlignment = Alignment.Center,
    ) {
      val targetModalChartHeight = (maxHeight - 260.dp).coerceIn(280.dp, 540.dp)

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .liquidGlassSurface(
              shape = RoundedCornerShape(28.dp),
              elevated = true,
              specularAccent = pnlColor,
            )
            .testTag("fullscreen_position_chart_dialog"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Header: Symbol + direction + live PnL + close position + dismiss dialog
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f).padding(end = 6.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = position.symbol,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
                Surface(
                  color = dirColor.copy(alpha = 0.18f),
                  shape = CircleShape,
                ) {
                  Text(
                    text = "${position.direction.label} ${position.leverage}x",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = dirColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              OdometerText(
                text =
                  "$pnlPrefix$${QuickTradeCalculator.formatUsdt(abs(position.unrealizedPnl))}$roeStr",
                style =
                  TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                color = pnlColor,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              OutlinedButton(
                onClick = onRequestClosePosition,
                enabled = !isClosing,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = pnlColor.copy(alpha = 0.14f),
                    contentColor = pnlColor,
                  ),
                border = BorderStroke(1.dp, pnlColor.copy(alpha = 0.55f)),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                if (isClosing) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = pnlColor,
                  )
                } else {
                  Text(
                    text = "Cerrar",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("fullscreen_chart_dismiss_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Cerrar vista ampliada",
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          // Expanded pro candlestick chart
          PositionLevelChart(
            position = position,
            candles = candles,
            timeframe = timeframe,
            isLoadingCandles = isLoadingCandles,
            priceHistory = priceHistory,
            analytics = analytics,
            beLabel = beLabel,
            expanded = true,
            onTimeframeSelected = onTimeframeSelected,
            customHeight = targetModalChartHeight,
            isFullscreenMode = true,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

          // Clean 2×3 telemetry footer
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            DialogStatItem(label = "Entry", value = entryStr)
            DialogStatItem(
              label = if (exchange == ExchangeId.BITGET) "Equilibrio (BE)" else "Equilibrio (PE)",
              value = beStr,
              valueColor = tradingColors.consoleInfo,
            )
            DialogStatItem(
              label = if (analytics.isSlProtected) "SL ✓" else "SL",
              value = slStr,
              valueColor =
                when {
                  position.stopLossPrice == null -> MaterialTheme.colorScheme.onSurfaceVariant
                  analytics.isSlProtected -> tradingColors.longAccent
                  else -> tradingColors.shortAccent
                },
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            DialogStatItem(
              label = "Tamaño",
              value = "$qtyStr ($${QuickTradeCalculator.formatUsdt(analytics.notionalUsdt)})",
            )
            DialogStatItem(
              label = "Margen",
              value = "${QuickTradeCalculator.formatUsdt(position.marginUsed)} USDT",
            )
            DialogStatItem(
              label = "Liquidación",
              value = liqStr,
              valueColor = tradingColors.consoleWarn,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DialogStatItem(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 10.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      color = valueColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun OffScreenLevelBadge(
  text: String,
  color: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
    shape = CircleShape,
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .border(0.8.dp, color.copy(alpha = 0.55f), CircleShape)
        .clip(CircleShape)
        .clickable(onClick = onClick),
  ) {
    Text(
      text = text,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 7.5.sp,
      fontWeight = FontWeight.Bold,
      color = color,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
