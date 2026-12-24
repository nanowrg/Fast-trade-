package com.example.domain.math

import com.example.domain.model.CalculationOutcome
import com.example.domain.model.ContractSpec
import com.example.domain.model.OrderCalculationRequest
import com.example.domain.model.OrderCalculationResult
import com.example.domain.model.RiskTier
import com.example.domain.model.TradeDirection
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

/**
 * Implements the exact 4-step mathematical logic and 5 strict validations specified for Bitget
 * QuickTrade without force-adjusting sizes or bypassing rejections.
 */
object QuickTradeCalculator {

  const val DEFAULT_SAFETY_BUFFER = 0.005
  const val DEFAULT_SLIDER_MIN_OFFSET_PCT = -1.0
  const val DEFAULT_SLIDER_MAX_OFFSET_PCT = 3.0

  data class PreviewLiquidationEstimate(
    val leverageRaw: Double?,
    val leverage: Int?,
    val liquidationPrice: Double?,
    val isSlCrossed: Boolean,
    val statusWarning: String?,
  )

  fun effectiveSafetyBuffer(offsetPct: Double): Double {
    val safeOffset = if (offsetPct.isFinite()) offsetPct else 0.0
    return DEFAULT_SAFETY_BUFFER + safeOffset / 100.0
  }

  /**
   * Computes a non-throwing visual preview estimate using the exact Step 2 + Step 4 formula
   * so the Settings chart can display where liquidation lands even when Validation #4 rejects.
   */
  fun estimatePreviewLiquidation(
    entryPrice: Double,
    stopLossPrice: Double,
    contract: ContractSpec,
    riskTiers: List<RiskTier>,
    safetyBuffer: Double,
  ): PreviewLiquidationEstimate {
    if (!entryPrice.isFinite() || !stopLossPrice.isFinite() || entryPrice <= 0.0 || stopLossPrice <= 0.0 || entryPrice == stopLossPrice) {
      return PreviewLiquidationEstimate(null, null, null, false, "Precios de ejemplo inválidos.")
    }
    val tier1 = riskTiers.minByOrNull { it.startUnit }
      ?: return PreviewLiquidationEstimate(null, null, null, false, "Sin niveles de riesgo.")

    val direction = if (stopLossPrice < entryPrice) TradeDirection.LONG else TradeDirection.SHORT
    val slFrac = abs(entryPrice - stopLossPrice) / entryPrice
    val mmr = tier1.keepMarginRate
    val takerFee = contract.takerFeeRate
    val effectiveBuffer = if (safetyBuffer.isFinite()) safetyBuffer else DEFAULT_SAFETY_BUFFER
    val denominator = slFrac + mmr + takerFee + effectiveBuffer

    if (!denominator.isFinite() || denominator <= 0.0) {
      return PreviewLiquidationEstimate(
        leverageRaw = null,
        leverage = null,
        liquidationPrice = null,
        isSlCrossed = true,
        statusWarning = "Margen negativo: denominador ≤ 0 (será rechazada).",
      )
    }

    val leverageRaw = 1.0 / denominator
    if (!leverageRaw.isFinite()) {
      return PreviewLiquidationEstimate(null, null, null, true, "Apalancamiento fuera de rango.")
    }
    val leverageFloored = floor(leverageRaw).toInt()
    val tier1MaxLever = if (tier1.maxLever > 0) tier1.maxLever else contract.maxLever
    val leverage = minOf(leverageFloored, contract.maxLever, tier1MaxLever)

    if (leverage < 1) {
      return PreviewLiquidationEstimate(
        leverageRaw = leverageRaw,
        leverage = 0,
        liquidationPrice = null,
        isSlCrossed = false,
        statusWarning = "Apalancamiento < 1x (buffer demasiado amplio).",
      )
    }

    val liqPrice =
      when (direction) {
        TradeDirection.LONG -> entryPrice * (1.0 - 1.0 / leverage) / (1.0 - mmr + takerFee)
        TradeDirection.SHORT -> entryPrice * (1.0 + 1.0 / leverage) / (1.0 + mmr + takerFee)
      }

    val isCrossed =
      when (direction) {
        TradeDirection.LONG -> stopLossPrice <= liqPrice
        TradeDirection.SHORT -> stopLossPrice >= liqPrice
      }

    val warning =
      when {
        isCrossed -> "Liq cruza el SL (Validación #4 la rechazará)."
        leverageFloored > minOf(contract.maxLever, tier1MaxLever) ->
          "Topeado al máx. del par (${leverage}x)."
        else -> null
      }

    return PreviewLiquidationEstimate(
      leverageRaw = leverageRaw,
      leverage = leverage,
      liquidationPrice = liqPrice,
      isSlCrossed = isCrossed,
      statusWarning = warning,
    )
  }

  fun calculate(request: OrderCalculationRequest): CalculationOutcome {
    val balance = request.balance
    val riskPct = request.riskPct
    val entryPrice = request.entryPrice
    val stopLossPrice = request.stopLossPrice
    val contract = request.contract
    val sortedTiers = request.riskTiers.sortedBy { it.startUnit }

    if (balance <= 0.0 || !balance.isFinite()) {
      return CalculationOutcome.Rejected("Balance disponible inválido: $balance USDT.")
    }
    if (riskPct <= 0.0 || riskPct > 100.0 || !riskPct.isFinite()) {
      return CalculationOutcome.Rejected("% Riesgo inválido: $riskPct%.")
    }
    if (entryPrice <= 0.0 || !entryPrice.isFinite()) {
      return CalculationOutcome.Rejected("Entry Price inválido: $entryPrice.")
    }
    if (stopLossPrice <= 0.0 || !stopLossPrice.isFinite()) {
      return CalculationOutcome.Rejected("Stop Loss inválido: $stopLossPrice.")
    }
    if (entryPrice == stopLossPrice) {
      return CalculationOutcome.Rejected("Entry Price y Stop Loss no pueden ser iguales.")
    }
    if (sortedTiers.isEmpty()) {
      return CalculationOutcome.Rejected(
        "Tabla de risk_tiers vacía para ${contract.symbol}."
      )
    }

    val direction =
      if (stopLossPrice < entryPrice) TradeDirection.LONG else TradeDirection.SHORT

    val takerFee = contract.takerFeeRate
    val tier1 = sortedTiers.first()
    val mmrTier1 = tier1.keepMarginRate

    // Step 1: SL Fraction
    val slFrac = abs(entryPrice - stopLossPrice) / entryPrice

    // Step 2: Dynamic Leverage
    // leverage_raw = 1 / (sl_frac + mmr_tier1 + taker_fee + safety_buffer)
    val effectiveBuffer =
      if (request.safetyBuffer.isFinite()) request.safetyBuffer
      else DEFAULT_SAFETY_BUFFER
    val denominator = slFrac + mmrTier1 + takerFee + effectiveBuffer
    if (denominator <= 0.0) {
      return CalculationOutcome.Rejected("Denominador de apalancamiento inválido.")
    }
    val leverageRaw = 1.0 / denominator
    val leverageFloored = floor(leverageRaw).toInt()
    val tier1MaxLever = if (tier1.maxLever > 0) tier1.maxLever else contract.maxLever
    var leverage = minOf(leverageFloored, contract.maxLever, tier1MaxLever)

    if (leverage < 1) {
      return CalculationOutcome.Rejected(
        "Distancia de Stop Loss (${String.format("%.2f", slFrac * 100)}%) demasiado amplia: leverage calculado < 1x ($leverageFloored)."
      )
    }

    // Step 3: Position Sizing
    val lossPerBase = entryPrice * (slFrac + takerFee * (1.0 + stopLossPrice / entryPrice))
    if (lossPerBase <= 0.0) {
      return CalculationOutcome.Rejected("loss_per_base inválido: $lossPerBase.")
    }

    val maxRiskUsdt = balance * (riskPct / 100.0)
    val sizeFromRisk = maxRiskUsdt / lossPerBase
    val sizeFromMargin = (balance * leverage) / entryPrice
    val finalSizeRaw = min(sizeFromRisk, sizeFromMargin)

    val (finalSize, formattedSize) = applySizeStep(finalSizeRaw, contract)
    if (finalSize <= 0.0) {
      return CalculationOutcome.Rejected(
        "Tamaño redondeado hacia abajo es 0 (raw=${formatDecimal(finalSizeRaw, 6)}, step=${contract.sizeMultiplierStr})."
      )
    }

    // MMR Lookup based on final position notional value in risk_tiers
    val notionalValue = finalSize * entryPrice
    val matchedTier = findMatchingTier(notionalValue, sortedTiers)
    val mmr = matchedTier.keepMarginRate
    if (matchedTier.maxLever in 1 until leverage) {
      leverage = min(leverage, matchedTier.maxLever)
    }

    // Step 4: Liquidation Price
    val liquidationPrice =
      when (direction) {
        TradeDirection.LONG ->
          entryPrice * (1.0 - 1.0 / leverage) / (1.0 - mmr + takerFee)
        TradeDirection.SHORT ->
          entryPrice * (1.0 + 1.0 / leverage) / (1.0 + mmr + takerFee)
      }

    // Strict Validations (reject on ANY failure, never force-adjust)
    // 1. final_size < minTradeNum -> REJECT
    if (finalSize < contract.minTradeNum) {
      return CalculationOutcome.Rejected(
        "Validación #1 fallida: Size ($formattedSize) < minTradeNum (${contract.minTradeNum})."
      )
    }

    // 2. (final_size * entry_price) < minTradeUSDT -> REJECT
    if (notionalValue < contract.minTradeUSDT) {
      return CalculationOutcome.Rejected(
        "Validación #2 fallida: Valor nocional (${formatUsdt(notionalValue)} USDT) < minTradeUSDT (${contract.minTradeUSDT} USDT)."
      )
    }

    // 3. (final_size * loss_per_base) > (balance * risk_pct / 100) -> REJECT
    val estimatedLoss = finalSize * lossPerBase
    if (estimatedLoss > maxRiskUsdt) {
      return CalculationOutcome.Rejected(
        "Validación #3 fallida: Pérdida estimada (${formatUsdt(estimatedLoss)} USDT) > riesgo máx (${formatUsdt(maxRiskUsdt)} USDT)."
      )
    }

    // 4. Crossing check: LONG SL <= Liquidation -> REJECT; SHORT SL >= Liquidation -> REJECT
    when (direction) {
      TradeDirection.LONG -> {
        if (stopLossPrice <= liquidationPrice) {
          return CalculationOutcome.Rejected(
            "Validación #4 fallida (LONG): Stop Loss (${formatPrice(stopLossPrice, contract.pricePlace)}) <= Liquidación (${formatPrice(liquidationPrice, contract.pricePlace)})."
          )
        }
      }
      TradeDirection.SHORT -> {
        if (stopLossPrice >= liquidationPrice) {
          return CalculationOutcome.Rejected(
            "Validación #4 fallida (SHORT): Stop Loss (${formatPrice(stopLossPrice, contract.pricePlace)}) >= Liquidación (${formatPrice(liquidationPrice, contract.pricePlace)})."
          )
        }
      }
    }

    // 5. Required margin (final_size * entry_price / leverage) > balance -> REJECT
    val marginUsed = (finalSize * entryPrice) / leverage
    if (marginUsed > balance) {
      return CalculationOutcome.Rejected(
        "Validación #5 fallida: Margen requerido (${formatUsdt(marginUsed)} USDT) > Balance (${formatUsdt(balance)} USDT)."
      )
    }

    val formattedEntry = formatPrice(entryPrice, contract.pricePlace, contract.priceEndStep)
    val formattedSl = formatPrice(stopLossPrice, contract.pricePlace, contract.priceEndStep)
    if (formattedEntry == formattedSl) {
      return CalculationOutcome.Rejected(
        "Entry Price ($formattedEntry) y Stop Loss ($formattedSl) coinciden tras redondear al tick de ${contract.symbol}."
      )
    }

    return CalculationOutcome.Valid(
      OrderCalculationResult(
        direction = direction,
        slFrac = slFrac,
        leverage = leverage,
        finalSize = finalSize,
        formattedSize = formattedSize,
        formattedEntryPrice = formattedEntry,
        formattedStopLossPrice = formattedSl,
        mmr = mmr,
        liquidationPrice = liquidationPrice,
        marginUsed = marginUsed,
        maxLossAtSl = estimatedLoss,
        notionalValue = notionalValue,
        riskPct = riskPct,
      )
    )
  }

  private fun applySizeStep(rawSize: Double, contract: ContractSpec): Pair<Double, String> {
    if (rawSize <= 0.0 || !rawSize.isFinite()) return 0.0 to "0"
    val stepBd =
      runCatching { BigDecimal(contract.sizeMultiplierStr) }
        .getOrElse { BigDecimal.valueOf(contract.sizeMultiplier) }
    if (stepBd <= BigDecimal.ZERO) {
      val rounded = BigDecimal.valueOf(rawSize).setScale(contract.volumePlace, RoundingMode.DOWN)
      return rounded.toDouble() to rounded.stripTrailingZeros().toPlainString()
    }
    val rawBd = BigDecimal.valueOf(rawSize)
    val steps = rawBd.divide(stepBd, 0, RoundingMode.DOWN)
    val quantized = steps.multiply(stepBd)
    val scale = maxOf(contract.volumePlace, stepBd.scale()).coerceAtLeast(0)
    val formatted =
      quantized.setScale(scale, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
    return quantized.toDouble() to formatted
  }

  private fun findMatchingTier(notionalUsdt: Double, sortedTiers: List<RiskTier>): RiskTier {
    return sortedTiers.firstOrNull { tier ->
      notionalUsdt >= tier.startUnit && (tier.endUnit <= 0.0 || notionalUsdt <= tier.endUnit)
    } ?: sortedTiers.last()
  }

  fun formatPrice(price: Double, pricePlace: Int, priceEndStep: Int = 1): String {
    if (!price.isFinite()) return "0"
    val scale = pricePlace.coerceIn(0, 12)
    val bd = BigDecimal.valueOf(price)
    if (priceEndStep > 1) {
      val step = BigDecimal.valueOf(priceEndStep.toLong()).movePointLeft(scale)
      if (step > BigDecimal.ZERO) {
        val ticks = bd.divide(step, 0, RoundingMode.HALF_UP)
        return ticks.multiply(step).setScale(scale, RoundingMode.HALF_UP).toPlainString()
      }
    }
    return bd.setScale(scale, RoundingMode.HALF_UP).toPlainString()
  }

  /**
   * Detects when a LIMIT entry price crosses the current order book and would either fail
   * POST_ONLY or fill at Market. Returns null when passive, or a user-facing warning message.
   */
  fun validatePassiveLimitPrice(
    direction: TradeDirection,
    entryPrice: Double,
    livePrice: Double?,
    bestBid: Double?,
    bestAsk: Double?,
    pricePlace: Int = 4,
    priceEndStep: Int = 1,
  ): String? {
    if (!entryPrice.isFinite() || entryPrice <= 0.0) return "Entry Price inválido."
    return when (direction) {
      TradeDirection.LONG -> {
        val askRef = bestAsk?.takeIf { it > 0.0 }
        val lastRef = livePrice?.takeIf { it > 0.0 }
        when {
          askRef != null && entryPrice >= askRef -> {
            val fmtEntry = formatPrice(entryPrice, pricePlace, priceEndStep)
            val fmtAsk = formatPrice(askRef, pricePlace, priceEndStep)
            "Aviso: se abrirá a mercado (Entry $fmtEntry >= Ask $fmtAsk). Se intentará LIMIT Post-Only primero y Market como 2ª opción."
          }
          askRef == null && lastRef != null && entryPrice > lastRef -> {
            val fmtEntry = formatPrice(entryPrice, pricePlace, priceEndStep)
            val fmtLast = formatPrice(lastRef, pricePlace, priceEndStep)
            "Aviso: se abrirá a mercado (Entry $fmtEntry > precio actual $fmtLast). Se intentará LIMIT Post-Only primero y Market como 2ª opción."
          }
          else -> null
        }
      }
      TradeDirection.SHORT -> {
        val bidRef = bestBid?.takeIf { it > 0.0 }
        val lastRef = livePrice?.takeIf { it > 0.0 }
        when {
          bidRef != null && entryPrice <= bidRef -> {
            val fmtEntry = formatPrice(entryPrice, pricePlace, priceEndStep)
            val fmtBid = formatPrice(bidRef, pricePlace, priceEndStep)
            "Aviso: se abrirá a mercado (Entry $fmtEntry <= Bid $fmtBid). Se intentará LIMIT Post-Only primero y Market como 2ª opción."
          }
          bidRef == null && lastRef != null && entryPrice < lastRef -> {
            val fmtEntry = formatPrice(entryPrice, pricePlace, priceEndStep)
            val fmtLast = formatPrice(lastRef, pricePlace, priceEndStep)
            "Aviso: se abrirá a mercado (Entry $fmtEntry < precio actual $fmtLast). Se intentará LIMIT Post-Only primero y Market como 2ª opción."
          }
          else -> null
        }
      }
    }
  }

  /**
   * Determines whether falling back to a MARKET order keeps Stop Loss risk at or below the
   * planned [entryPrice] risk:
   * - LONG (SL < Entry): current Ask/Last <= entryPrice (opens lower or equal -> less loss to SL).
   * - SHORT (SL > Entry): current Bid/Last >= entryPrice (opens higher or equal -> less loss to SL).
   * Returns false when market price is unknown or would increase SL distance.
   */
  fun isMarketFallbackSafeForSl(
    direction: TradeDirection,
    entryPrice: Double,
    livePrice: Double?,
    bestBid: Double?,
    bestAsk: Double?,
  ): Boolean {
    if (!entryPrice.isFinite() || entryPrice <= 0.0) return false
    return when (direction) {
      TradeDirection.LONG -> {
        val execPrice = bestAsk?.takeIf { it > 0.0 } ?: livePrice?.takeIf { it > 0.0 } ?: return false
        execPrice <= entryPrice
      }
      TradeDirection.SHORT -> {
        val execPrice = bestBid?.takeIf { it > 0.0 } ?: livePrice?.takeIf { it > 0.0 } ?: return false
        execPrice >= entryPrice
      }
    }
  }

  fun formatUsdt(amount: Double): String {
    if (!amount.isFinite()) return "0.00"
    return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toPlainString()
  }

  private fun formatDecimal(value: Double, decimals: Int): String {
    if (!value.isFinite()) return "0"
    return BigDecimal.valueOf(value)
      .setScale(decimals, RoundingMode.DOWN)
      .stripTrailingZeros()
      .toPlainString()
  }
}
