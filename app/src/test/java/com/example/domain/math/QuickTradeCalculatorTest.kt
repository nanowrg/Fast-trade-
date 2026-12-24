package com.example.domain.math

import com.example.domain.model.CalculationOutcome
import com.example.domain.model.ContractSpec
import com.example.domain.model.OrderCalculationRequest
import com.example.domain.model.RiskTier
import com.example.domain.model.TradeDirection
import kotlin.math.floor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickTradeCalculatorTest {

  private val btcContract =
    ContractSpec(
      symbol = "BTCUSDT",
      baseCoin = "BTC",
      quoteCoin = "USDT",
      minTradeNum = 0.001,
      minTradeUSDT = 5.0,
      sizeMultiplier = 0.001,
      sizeMultiplierStr = "0.001",
      pricePlace = 1,
      volumePlace = 3,
      takerFeeRate = 0.0006,
      maxLever = 125,
      symbolStatus = "normal",
    )

  private val btcTiers =
    listOf(
      RiskTier(level = 1, startUnit = 0.0, endUnit = 150_000.0, keepMarginRate = 0.004, maxLever = 125),
      RiskTier(level = 2, startUnit = 150_000.0, endUnit = 500_000.0, keepMarginRate = 0.005, maxLever = 100),
    )

  @Test
  fun `long calculation matches exact formulas and passes all 5 validations`() {
    val balance = 1000.0
    val riskPct = 2.0
    val entry = 50_000.0
    val sl = 49_000.0 // slFrac = 0.02

    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = sl,
          contract = btcContract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Valid)
    val result = (outcome as CalculationOutcome.Valid).result
    assertEquals(TradeDirection.LONG, result.direction)

    // Expected leverage: floor(1 / (0.02 + 0.004 + 0.0006 + 0.005)) = floor(1 / 0.0296) = 33
    val expectedLev = floor(1.0 / (0.02 + 0.004 + 0.0006 + 0.005)).toInt()
    assertEquals(expectedLev, result.leverage)

    // Expected liquidation < stopLoss
    assertTrue(result.liquidationPrice < sl)
    assertTrue(result.marginUsed <= balance)
    assertTrue(result.maxLossAtSl <= balance * (riskPct / 100.0))
    assertTrue(result.finalSize >= btcContract.minTradeNum)
    assertTrue(result.notionalValue >= btcContract.minTradeUSDT)
  }

  @Test
  fun `short calculation matches exact formulas and places liquidation above stop loss`() {
    val balance = 1000.0
    val riskPct = 2.0
    val entry = 50_000.0
    val sl = 51_000.0 // slFrac = 0.02

    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = sl,
          contract = btcContract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Valid)
    val result = (outcome as CalculationOutcome.Valid).result
    assertEquals(TradeDirection.SHORT, result.direction)
    assertTrue(result.liquidationPrice > sl)
    assertTrue(result.marginUsed <= balance)
    assertTrue(result.maxLossAtSl <= 20.0)
  }

  @Test
  fun `rejects when final size is below minTradeNum`() {
    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 10.0,
          riskPct = 0.5, // max risk 0.05 USDT -> tiny size < 0.001 BTC
          entryPrice = 50_000.0,
          stopLossPrice = 49_000.0,
          contract = btcContract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Rejected)
  }

  @Test
  fun `rejects when notional is below minTradeUSDT`() {
    val highMinContract = btcContract.copy(minTradeUSDT = 1000.0)
    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 200.0,
          riskPct = 1.0, // risk 2 USDT -> size = 0.001 >= minTradeNum, notional = 50 USDT < 1000 USDT
          entryPrice = 50_000.0,
          stopLossPrice = 49_000.0,
          contract = highMinContract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Rejected)
    assertTrue((outcome as CalculationOutcome.Rejected).reason.contains("minTradeUSDT"))
  }

  @Test
  fun `rejects when entry equals stop loss`() {
    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 1000.0,
          riskPct = 2.0,
          entryPrice = 50_000.0,
          stopLossPrice = 50_000.0,
          contract = btcContract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Rejected)
  }

  @Test
  fun `formatPrice quantizes to priceEndStep ticks`() {
    assertEquals("61.05", QuickTradeCalculator.formatPrice(61.057, pricePlace = 2, priceEndStep = 5))
    assertEquals("61.10", QuickTradeCalculator.formatPrice(61.088, pricePlace = 2, priceEndStep = 5))
    assertEquals("60.434", QuickTradeCalculator.formatPrice(60.434, pricePlace = 3, priceEndStep = 1))
  }

  @Test
  fun `rejects when entry and stop loss collapse to same tick after priceEndStep rounding`() {
    val step5Contract = btcContract.copy(pricePlace = 2, priceEndStep = 5)
    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 1000.0,
          riskPct = 2.0,
          entryPrice = 100.04,
          stopLossPrice = 100.03,
          contract = step5Contract,
          riskTiers = btcTiers,
        )
      )

    assertTrue(outcome is CalculationOutcome.Rejected)
  }

  @Test
  fun `validatePassiveLimitPrice warns when LONG crosses ask and allows passive bid`() {
    val crossed =
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = TradeDirection.LONG,
        entryPrice = 61.058,
        livePrice = 60.434,
        bestBid = 60.490,
        bestAsk = 60.508,
        pricePlace = 3,
      )
    assertTrue(crossed != null && crossed.contains("se abrirá a mercado"))

    val passive =
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = TradeDirection.LONG,
        entryPrice = 60.400,
        livePrice = 60.434,
        bestBid = 60.490,
        bestAsk = 60.508,
        pricePlace = 3,
      )
    assertEquals(null, passive)
  }

  @Test
  fun `validatePassiveLimitPrice warns when SHORT crosses bid and handles missing orderbook fallback`() {
    val crossedShort =
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = TradeDirection.SHORT,
        entryPrice = 60.400,
        livePrice = 60.434,
        bestBid = 60.434,
        bestAsk = 60.508,
        pricePlace = 3,
      )
    assertTrue(crossedShort != null && crossedShort.contains("se abrirá a mercado"))

    val fallbackCrossedLong =
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = TradeDirection.LONG,
        entryPrice = 61.058,
        livePrice = 60.434,
        bestBid = null,
        bestAsk = null,
        pricePlace = 3,
      )
    assertTrue(fallbackCrossedLong != null && fallbackCrossedLong.contains("se abrirá a mercado"))

    val passiveShort =
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = TradeDirection.SHORT,
        entryPrice = 60.800,
        livePrice = 60.434,
        bestBid = null,
        bestAsk = null,
        pricePlace = 3,
      )
    assertEquals(null, passiveShort)
  }

  @Test
  fun `isMarketFallbackSafeForSl allows Market only when SL risk does not worsen`() {
    // LONG (SL < Entry): safe ONLY when Ask/Last <= Entry
    assertTrue(
      QuickTradeCalculator.isMarketFallbackSafeForSl(
        direction = TradeDirection.LONG,
        entryPrice = 61.058,
        livePrice = 60.434,
        bestBid = 60.430,
        bestAsk = 60.450,
      )
    )
    assertTrue(
      !QuickTradeCalculator.isMarketFallbackSafeForSl(
        direction = TradeDirection.LONG,
        entryPrice = 60.000,
        livePrice = 60.434,
        bestBid = 60.430,
        bestAsk = 60.450,
      )
    )

    // SHORT (SL > Entry): safe ONLY when Bid/Last >= Entry
    assertTrue(
      QuickTradeCalculator.isMarketFallbackSafeForSl(
        direction = TradeDirection.SHORT,
        entryPrice = 60.000,
        livePrice = 60.434,
        bestBid = 60.430,
        bestAsk = 60.450,
      )
    )
    assertTrue(
      !QuickTradeCalculator.isMarketFallbackSafeForSl(
        direction = TradeDirection.SHORT,
        entryPrice = 61.000,
        livePrice = 60.434,
        bestBid = 60.430,
        bestAsk = 60.450,
      )
    )

    // Unknown market price -> fail safe (false)
    assertTrue(
      !QuickTradeCalculator.isMarketFallbackSafeForSl(
        direction = TradeDirection.LONG,
        entryPrice = 61.000,
        livePrice = null,
        bestBid = null,
        bestAsk = null,
      )
    )
  }

  @Test
  fun `effectiveSafetyBuffer applies offsets without clamping arbitrary percentages`() {
    assertEquals(0.005, QuickTradeCalculator.effectiveSafetyBuffer(0.0), 1e-9)
    assertEquals(0.0015, QuickTradeCalculator.effectiveSafetyBuffer(-0.35), 1e-9)
    assertEquals(0.010, QuickTradeCalculator.effectiveSafetyBuffer(0.50), 1e-9)
    assertEquals(-0.045, QuickTradeCalculator.effectiveSafetyBuffer(-5.0), 1e-9)
    assertEquals(0.105, QuickTradeCalculator.effectiveSafetyBuffer(10.0), 1e-9)
    assertEquals(0.005, QuickTradeCalculator.effectiveSafetyBuffer(Double.NaN), 1e-9)
    assertEquals(0.005, QuickTradeCalculator.effectiveSafetyBuffer(Double.POSITIVE_INFINITY), 1e-9)
  }

  @Test
  fun `extreme uncapped safetyBuffer offsets reject safely without exceptions`() {
    val entry = 90_000.0
    val longSl = 89_100.0 // 1% SL

    // Extreme negative offset drives denominator <= 0 -> safely Rejected
    val negOutcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 1000.0,
          riskPct = 1.0,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-5.0),
        )
      )
    assertTrue(negOutcome is CalculationOutcome.Rejected)

    // Extreme positive offset drives leverage < 1x -> safely Rejected
    val posOutcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 1000.0,
          riskPct = 1.0,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(150.0),
        )
      )
    assertTrue(posOutcome is CalculationOutcome.Rejected)

    // Preview helper reports null liq cleanly when denominator <= 0
    val negPreview =
      QuickTradeCalculator.estimatePreviewLiquidation(
        entryPrice = entry,
        stopLossPrice = longSl,
        contract = btcContract,
        riskTiers = btcTiers,
        safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-5.0),
      )
    assertTrue(negPreview.liquidationPrice == null && negPreview.isSlCrossed)

    // Preview helper plots SL crossing cleanly even when Validation #4 would reject
    val crossOutcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = 1000.0,
          riskPct = 1.0,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-1.2),
        )
      )
    val crossPreview =
      QuickTradeCalculator.estimatePreviewLiquidation(
        entryPrice = entry,
        stopLossPrice = longSl,
        contract = btcContract,
        riskTiers = btcTiers,
        safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-1.2),
      )
    assertTrue(crossOutcome is CalculationOutcome.Rejected)
    assertTrue(crossPreview.liquidationPrice != null && crossPreview.isSlCrossed)
  }

  @Test
  fun `tighter safetyBuffer increases leverage and moves liquidation closer to stop loss`() {
    val balance = 1000.0
    val riskPct = 1.0
    val entry = 90_000.0
    val longSl = 88_200.0 // 2% SL
    val shortSl = 91_800.0 // 2% SL

    val longBase =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(0.0),
        )
      ) as CalculationOutcome.Valid
    val longTight =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-0.35),
        )
      ) as CalculationOutcome.Valid
    val longWide =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = longSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(0.50),
        )
      ) as CalculationOutcome.Valid

    assertTrue(longTight.result.leverage > longBase.result.leverage)
    assertTrue(longWide.result.leverage < longBase.result.leverage)
    assertTrue(longTight.result.liquidationPrice > longBase.result.liquidationPrice)
    assertTrue(longWide.result.liquidationPrice < longBase.result.liquidationPrice)
    assertTrue(longTight.result.liquidationPrice < longSl)

    val shortBase =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = shortSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(0.0),
        )
      ) as CalculationOutcome.Valid
    val shortTight =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entry,
          stopLossPrice = shortSl,
          contract = btcContract,
          riskTiers = btcTiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(-0.35),
        )
      ) as CalculationOutcome.Valid

    assertTrue(shortTight.result.leverage > shortBase.result.leverage)
    assertTrue(shortTight.result.liquidationPrice < shortBase.result.liquidationPrice)
    assertTrue(shortTight.result.liquidationPrice > shortSl)
  }
}
