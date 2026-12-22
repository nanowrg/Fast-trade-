package com.example.domain.model

enum class ExchangeId(val id: String, val displayName: String, val shortLabel: String) {
  BITGET(id = "bitget", displayName = "Bitget", shortLabel = "bitget"),
  BITUNIX(id = "bitunix", displayName = "Bitunix", shortLabel = "bitunix");

  companion object {
    fun fromId(id: String?): ExchangeId =
      entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BITGET
  }
}

enum class TradeDirection(val apiSide: String, val holdSide: String, val label: String) {
  LONG(apiSide = "buy", holdSide = "long", label = "LONG"),
  SHORT(apiSide = "sell", holdSide = "short", label = "SHORT"),
}

data class ContractSpec(
  val symbol: String,
  val baseCoin: String,
  val quoteCoin: String,
  val minTradeNum: Double,
  val minTradeUSDT: Double,
  val sizeMultiplier: Double,
  val sizeMultiplierStr: String,
  val pricePlace: Int,
  val priceEndStep: Int = 1,
  val volumePlace: Int,
  val takerFeeRate: Double,
  val maxLever: Int,
  val symbolStatus: String,
)

data class RiskTier(
  val level: Int,
  val startUnit: Double,
  val endUnit: Double,
  val keepMarginRate: Double,
  val maxLever: Int,
)

data class OpenPosition(
  val id: String,
  val symbol: String,
  val direction: TradeDirection,
  val size: Double,
  val entryPrice: Double,
  val markPrice: Double?,
  val unrealizedPnl: Double,
  val marginUsed: Double,
  val leverage: Int,
  val liquidationPrice: Double?,
  val breakEvenPrice: Double?,
  val isBreakEvenExchangeNative: Boolean,
  val stopLossPrice: Double? = null,
  val takeProfitPrice: Double? = null,
  val openedAtMillis: Long = 0L,
  val pricePlace: Int,
  val volumePlace: Int,
) {
  val roePct: Double?
    get() = if (marginUsed > 0.0) (unrealizedPnl / marginUsed) * 100.0 else null
}

data class PendingOrder(
  val orderId: String,
  val symbol: String,
  val direction: TradeDirection,
  val price: Double,
  val qty: Double,
  val filledQty: Double = 0.0,
  val leverage: Int? = null,
  val stopLossPrice: Double? = null,
  val takeProfitPrice: Double? = null,
  val pricePlace: Int = 2,
  val volumePlace: Int = 3,
  val status: String = "PENDING",
)

data class OrderCalculationRequest(
  val balance: Double,
  val riskPct: Double,
  val entryPrice: Double,
  val stopLossPrice: Double,
  val contract: ContractSpec,
  val riskTiers: List<RiskTier>,
  val safetyBuffer: Double = 0.005,
)

data class OrderCalculationResult(
  val direction: TradeDirection,
  val slFrac: Double,
  val leverage: Int,
  val finalSize: Double,
  val formattedSize: String,
  val formattedEntryPrice: String,
  val formattedStopLossPrice: String,
  val mmr: Double,
  val liquidationPrice: Double,
  val marginUsed: Double,
  val maxLossAtSl: Double,
  val notionalValue: Double,
  val riskPct: Double,
)

sealed interface CalculationOutcome {
  data class Valid(val result: OrderCalculationResult) : CalculationOutcome

  data class Rejected(val reason: String) : CalculationOutcome
}

enum class LogLevel {
  INFO,
  CALC,
  SUCCESS,
  WARN,
  ERROR,
}

data class LogEntry(
  val id: Long,
  val timestamp: String,
  val level: LogLevel,
  val message: String,
)

enum class EquityRange(val label: String, val durationMillis: Long) {
  SESSION("Sesión", 6L * 60L * 60L * 1000L),
  DAY_24H("24H", 24L * 60L * 60L * 1000L),
  WEEK_7D("7D", 7L * 24L * 60L * 60L * 1000L),
}

data class EquityPoint(
  val timestampMillis: Long,
  val balanceUsdt: Double,
  val label: String? = null,
)

data class ClosedTradeDelta(
  val closedAtMillis: Long,
  val netProfitUsdt: Double,
  val symbol: String,
)

data class ExposedRiskSummary(
  val totalSlRiskUsdt: Double,
  val totalSlRiskPct: Double?,
  val unprotectedCount: Int,
  val allProtectedInProfit: Boolean,
)

data class PositionPricePoint(
  val timestampMillis: Long,
  val price: Double,
)

data class CandlePoint(
  val timestampMillis: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Double = 0.0,
) {
  val isBullish: Boolean
    get() = close >= open
}

enum class ChartTimeframe(
  val label: String,
  val bitgetGranularity: String,
  val bitunixInterval: String,
  val intervalMillis: Long,
) {
  M1(label = "1m", bitgetGranularity = "1m", bitunixInterval = "1m", intervalMillis = 60_000L),
  M5(label = "5m", bitgetGranularity = "5m", bitunixInterval = "5m", intervalMillis = 300_000L),
  M15(label = "15m", bitgetGranularity = "15m", bitunixInterval = "15m", intervalMillis = 900_000L),
  H1(label = "1H", bitgetGranularity = "1H", bitunixInterval = "1h", intervalMillis = 3_600_000L),
}

